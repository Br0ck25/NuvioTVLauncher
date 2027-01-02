package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.R
import com.nuvio.tv.livetv.player.PlaylistAnswered
import com.nuvio.tv.livetv.player.continueFromPane
import com.nuvio.tv.livetv.player.buildPanePlayer
import com.nuvio.tv.livetv.player.withAudioSync
import android.os.SystemClock
import com.nuvio.tv.livetv.model.LiveTvLoadReport
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.player.LiveStreamFormats
import com.nuvio.tv.livetv.player.LiveTvPlaybackController
import com.nuvio.tv.livetv.stalker.StalkerGateway
import dagger.hilt.android.EntryPointAccessors
import com.nuvio.tv.ui.screens.settings.MemoryBudget
import com.nuvio.vpn.android.VpnPlaybackDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** A pane checks how many frames it showed every few seconds and reports on a minute of playing. */
private const val SMOOTHNESS_SAMPLE_MS = 10_000L
private const val SMOOTHNESS_REPORT_MS = 60_000L

private fun decodersOpen(): Int = MultiviewDecoderReport.openPlayers.count { it.videoDecoderCounters != null }

// Single-player continuity across Multi-view contributed by ghbarker (2026) for Nuvio + IPTV.
internal interface VideoPane : MultiviewPanePlayer {
    val player: ExoPlayer
    fun continueSingle(live: LiveTvPlaybackController, selected: LiveChannel): Boolean
}

private fun Player.canContinue() = playerError == null &&
    (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING)

// The single player still owns its original source, including any rolling rewind buffer.
// Only the presentation and the authority to grant audio move to the grid.
@OptIn(UnstableApi::class)
internal class LivePane(
    private val owner: LiveTvPlaybackController,
    override val player: ExoPlayer,
    private val changed: () -> Unit,
) : VideoPane, Player.Listener {
    private val originalTracks = player.trackSelectionParameters
    private val originalVolume = player.volume
    private var audible: Boolean? = null

    init {
        player.volume = 0f
        owner.setPaneBudget(MultiviewBufferBudget.bytesPerPane(MultiviewBufferBudget.totalBytes(MemoryBudget.heapMb)))
        player.setAudioAttributes(player.audioAttributes, false)
        player.addListener(this)
    }

    fun matches(channel: LiveChannel) = owner.player === player && owner.canShareLivePlayer(channel.key, channel)

    override val playback get() = MultiviewPanePlayback(
        isBuffering = player.playbackState == Player.STATE_BUFFERING,
        isPlaying = player.isPlaying,
        error = owner.state.value.error,
        isHdr = MultiviewDecoderReport.isHdr(player.videoFormat),
    )

    override fun onEvents(player: Player, events: Player.Events) = changed()
    override fun prepare(channel: LiveChannel) = error("Live stream is already prepared")
    override fun setPlaying(playing: Boolean) { player.playWhenReady = playing }
    override fun setAudible(audible: Boolean) {
        if (this.audible == audible) return
        this.audible = audible
        player.volume = 0f
        player.trackSelectionParameters = originalTracks.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !audible)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .setMaxVideoSize(if (audible) 1280 else 960, if (audible) 720 else 540)
            .build()
        if (audible) player.volume = originalVolume
    }

    override fun continueSingle(live: LiveTvPlaybackController, selected: LiveChannel): Boolean {
        if (live !== owner || live.player !== player || !owner.resumeSharedChannel(selected)) return false
        player.removeListener(this)
        player.trackSelectionParameters = originalTracks
        player.setAudioAttributes(player.audioAttributes, true)
        player.volume = originalVolume
        player.play()
        owner.detach()
        return true
    }

    override fun release() {
        player.removeListener(this)
        if (owner.player === player) owner.releaseNow()
        owner.detach()
    }
}

@OptIn(UnstableApi::class)
internal class AndroidMultiviewPanePlayer(
    context: Context,
    private val live: LiveTvPlaybackController,
    bufferBytes: Int,
    private val onChanged: () -> Unit,
    private val autoReconnect: () -> Boolean,
    private val switchToBackup: (MultiviewPanePlayer, LiveChannel) -> Boolean,
    private val diagnostics: MultiviewPlaybackDiagnostics,
) : VideoPane {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var resolveJob: Job? = null
    private var generation = 0L
    private var resolving = false
    private var mediaPolicy: com.nuvio.tv.livetv.stalker.StalkerMediaPolicy? = null
    private var released = false
    private var error: String? = null
    /** Whether the current stream carries HDR, once its format is known. */
    private var isHdr = false
    /** The channel this pane is showing, kept so a dropped stream can be reconnected. */
    private var channel: LiveChannel? = null
    private var wantPlaying = false
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0
    /** When the stream last started playing; a stream that keeps going a while earns fresh tries. */
    private var playingSince = 0L
    private var reconnecting = false
    /** The link and format this pane is trying (they change when the full-screen player's fallbacks apply). */
    private var streamUrl: String? = null
    private var streamMime: String? = null
    private var hlsFallback: LiveStreamFormats.HlsFallback? = null
    private var formatGuess = 0
    private var diagnosticUrl: String? = null
    private var diagnosticReader: MultiviewPlaybackDiagnostics.Reader? = null
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (!released) {
                diagnosticReader?.stateChanged(player.playbackState, player.playWhenReady, player.isPlaying)
                onChanged()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (released) return
            if (isPlaying) {
                hlsFallback?.started(streamUrl, streamMime)
                playingSince = SystemClock.elapsedRealtime()
                if (reconnecting) { reconnecting = false; onChanged() }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (released) return
            diagnosticReader?.failed(error.errorCode)
            val message = appContext.withAppLocale().getString(MultiviewPlaybackErrors.describe(error))
            // A failed pane must not retain an adaptive manifest refresh or provider connection.
            player.stop()
            player.clearMediaItems()
            if (tryOtherFormat(error)) return
            if (MultiviewPlaybackErrors.isRetryable(error) && scheduleReconnect(error.errorCodeName)) return
            fail(message, error.errorCodeName)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!released && playbackState == Player.STATE_ENDED) {
                // A live stream never really ends: the provider closed the connection (a network
                // blip, or its connection limit). Reconnect like the main player does.
                player.stop()
                player.clearMediaItems()
                if (scheduleReconnect("stream ended")) return
                fail(appContext.withAppLocale().getString(R.string.iptv_multiview_error_lost))
            }
        }
    }

    /**
     * The full-screen player's format fallbacks: a link that doesn't say what it is is tried as
     * HLS, then DASH; an HLS playlist that can't be read moves to the provider's TS link, then is
     * read as plain TS. True when another try was started.
     */
    private fun tryOtherFormat(error: PlaybackException): Boolean {
        val ch = channel ?: return false
        if (ch.stalkerRef != null || com.nuvio.tv.livetv.data.AddonChannels.isRef(ch.url)) return false
        val url = streamUrl ?: ch.url
        val formatError = LiveStreamFormats.isMalformedManifest(error) || LiveStreamFormats.isUnrecognizedFormat(error)
        // A ".ts" link that answered with a playlist: no need to guess.
        val playlist = PlaylistAnswered.causes(error) && hlsFallback?.takePlaylistAnswer(url) == true
        val forgotten = !playlist && formatError && hlsFallback?.dropRemembered(url, streamMime) == true
        val alternate = if (playlist || forgotten) null
            else hlsFallback?.afterFailure(LiveStreamFormats.isMalformedManifest(error), url)
        if (playlist) {
            streamMime = MimeTypes.APPLICATION_M3U8
            LiveTvLoadReport.add("Multiview: ${ch.name}: the link answered with a playlist; reading it as HLS")
        } else if (forgotten) {
            streamMime = null
        } else if (alternate != null) {
            streamUrl = alternate.url
            streamMime = alternate.mimeType
            LiveTvLoadReport.add("Multiview: ${ch.name}: trying another live format (${error.errorCodeName})")
        } else if (LiveStreamFormats.isUnrecognizedFormat(error) && formatGuess < LiveStreamFormats.FORMAT_GUESSES.size) {
            streamMime = LiveStreamFormats.FORMAT_GUESSES[formatGuess++]
            LiveTvLoadReport.add("Multiview: ${ch.name} failed (${error.errorCodeName}); trying it as ${streamMime?.substringAfter('/')}")
        } else return false
        connect(ch)
        player.playWhenReady = wantPlaying && this.error == null
        onChanged()
        return true
    }

    private fun fail(message: String, code: String? = null) {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnecting = false
        // Out of tries on this channel: a backup copy (or another stream of the game) if there is one.
        channel?.let { if (switchToBackup(this, it)) return }
        channel?.let { ch ->
            LiveTvLoadReport.add(
                "Multiview: ${ch.name} couldn't play" + (code?.let { " ($it)" } ?: "") + ": $message" +
                    (if (ch.stalkerRef == null) " · ${LiveStreamFormats.redact(streamUrl ?: ch.url)}" else "")
            )
        }
        error = message
        player.volume = 0f
        player.playWhenReady = false
        onChanged()
    }

    /** Try the channel again after a short wait; false when out of tries (or reconnect is off). */
    private fun scheduleReconnect(reason: String): Boolean {
        val ch = channel ?: return false
        if (!autoReconnect()) return false
        // Playing for a while since the last drop counts as recovered: start the tries over.
        if (playingSince > 0L && SystemClock.elapsedRealtime() - playingSince >= RECOVERED_AFTER_MS) reconnectAttempt = 0
        playingSince = 0L
        if (reconnectAttempt >= MAX_RECONNECTS) {
            LiveTvLoadReport.add("Multiview: ${ch.name} gave up after $MAX_RECONNECTS reconnects ($reason)")
            return false
        }
        val attempt = ++reconnectAttempt
        LiveTvLoadReport.add("Multiview: ${ch.name} dropped ($reason), reconnecting (try $attempt)")
        // Second drop in a row, like the full-screen player: move to a backup copy if there is one.
        if (attempt == 2 && switchToBackup(this, ch)) return true
        val expected = generation
        reconnectJob?.cancel()
        // The last picture stays up meanwhile (not "Loading…"); the pane shows a quiet mark if it drags on.
        reconnecting = true
        onChanged()
        reconnectJob = scope.launch {
            delay((attempt * 2_000L).coerceAtMost(10_000L))
            if (released || expected != generation) return@launch
            connect(ch)
            player.playWhenReady = wantPlaying && error == null
            onChanged()
        }
        return true
    }

    /** Channels whose decoder line is already in the report, so a reconnect doesn't repeat it. */
    private val decoderReported = mutableSetOf<String>()
    /** Channels whose picture size line is already in the report. */
    private val pictureReported = mutableSetOf<String>()
    /** Channels already reported as playing smoothly, so the good news is said once. */
    private val smoothReported = mutableSetOf<String>()

    // How many frames a second the pane really shows, measured only while it is playing.
    private var sampleCounters: androidx.media3.exoplayer.DecoderCounters? = null
    private var sampleShown = 0
    private var sampleSkipped = 0
    private var sampleAt = 0L
    private var sampleWasPlaying = false
    private var shownFrames = 0
    private var skippedFrames = 0
    private var playedMs = 0L

    private fun forgetSmoothness() {
        sampleCounters = null
        sampleWasPlaying = false
        shownFrames = 0
        skippedFrames = 0
        playedMs = 0L
    }

    private fun sampleSmoothness() {
        if (released) return
        val now = SystemClock.elapsedRealtime()
        val counters = player.videoDecoderCounters
        val playing = player.isPlaying
        counters?.ensureUpdated()
        if (counters != null && counters === sampleCounters && playing && sampleWasPlaying) {
            shownFrames += (counters.renderedOutputBufferCount - sampleShown).coerceAtLeast(0)
            skippedFrames += (counters.droppedBufferCount - sampleSkipped).coerceAtLeast(0)
            playedMs += now - sampleAt
        }
        sampleCounters = counters
        sampleShown = counters?.renderedOutputBufferCount ?: 0
        sampleSkipped = counters?.droppedBufferCount ?: 0
        sampleAt = now
        sampleWasPlaying = playing
        if (playedMs >= SMOOTHNESS_REPORT_MS) reportSmoothness()
    }

    /**
     * One line when a pane shows clearly fewer frames than its stream has (the "slide show"
     * look), at most once a minute; a pane that plays fine says so once per channel.
     */
    private fun reportSmoothness() {
        val shown = shownFrames
        val skipped = skippedFrames
        val ms = playedMs
        shownFrames = 0
        skippedFrames = 0
        playedMs = 0L
        val ch = channel ?: return
        if (ms <= 0L) return
        // Nothing drawn at all: the pane was put away behind a full-screen one, not choppy.
        if (shown == 0 && skipped == 0) return
        val format = player.videoFormat
        val perSecond = shown * 1000f / ms
        val streamRate = format?.frameRate?.takeIf { it > 0f }
        val choppy = (streamRate != null && perSecond < streamRate * 0.8f) ||
            (streamRate == null && perSecond < 22f) ||
            skipped > shown / 20
        val detail = "stream ${MultiviewDecoderReport.picture(format)}; $skipped skipped; " +
            "${decodersOpen()} Multiview decoders open; box ${MultiviewBoxHeat.describe(appContext)}"
        if (choppy) {
            smoothReported -= ch.key
            LiveTvLoadReport.add("Multiview: ${ch.name} is choppy: showed ${Math.round(perSecond)} frames a second ($detail)")
        } else if (smoothReported.add(ch.key)) {
            LiveTvLoadReport.add("Multiview: ${ch.name} is smooth: showed ${Math.round(perSecond)} frames a second ($detail)")
        }
    }

    /** Remembers whether the stream is HDR; says so once in the report when it first is. */
    private fun noteHdr(format: androidx.media3.common.Format?) {
        val hdr = MultiviewDecoderReport.isHdr(format)
        if (hdr == isHdr) return
        isHdr = hdr
        if (hdr) channel?.let {
            LiveTvLoadReport.add(
                "Multiview: ${it.name} is HDR (${MultiviewDecoderReport.describe(format)}); " +
                    "taken full screen it plays in the TV's video window so it does not look dark"
            )
        }
        onChanged()
    }

    /**
     * Which video decoder the box gave this pane and the picture's colour format, once per
     * channel, so a pane whose picture looks wrong (e.g. tinted) can be told apart from one that's fine.
     */
    private val decoderReport = object : androidx.media3.exoplayer.analytics.AnalyticsListener {
        override fun onVideoInputFormatChanged(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            format: androidx.media3.common.Format,
            decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
        ) {
            if (released) return
            val ch = channel ?: return
            noteHdr(format)
            if (format.width <= 0 || format.height <= 0) return
            if (!pictureReported.add("${ch.key}|${format.width}x${format.height}|${format.frameRate}")) return
            LiveTvLoadReport.add("Multiview: ${ch.name} picture ${MultiviewDecoderReport.picture(format)}")
        }

        override fun onVideoDecoderInitialized(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            if (released) return
            val ch = channel ?: return
            val f = player.videoFormat
            noteHdr(f)
            val key = "${ch.key}|$decoderName|${f?.sampleMimeType}|${f?.width}x${f?.height}|${f?.colorInfo}"
            if (!decoderReported.add(key)) return
            LiveTvLoadReport.add(
                "Multiview: ${ch.name} video decoder $decoderName (${decodersOpen()} Multiview decoders open); " +
                    MultiviewDecoderReport.describe(f)
            )
        }
    }

    private val buffer = live.newLiveBuffer()
    override val player: ExoPlayer = live.buildPanePlayer(buffer, bufferBytes)
        .apply {
            setUpAsPane()
            addListener(listener)
            addAnalyticsListener(decoderReport)
            MultiviewVideoWindows.reportOnce()
            MultiviewDecoderReport.openPlayers += this
        }

    init {
        scope.launch {
            while (true) {
                delay(SMOOTHNESS_SAMPLE_MS)
                sampleSmoothness()
                diagnostics.sample()
            }
        }
    }

    override val playback: MultiviewPanePlayback
        get() = MultiviewPanePlayback(
            isBuffering = !released && error == null && !reconnecting && (resolving || player.playbackState == Player.STATE_BUFFERING),
            isPlaying = !released && error == null && player.isPlaying,
            error = error,
            isReconnecting = !released && error == null && reconnecting,
            isHdr = !released && isHdr,
        )

    override fun prepare(channel: LiveChannel) {
        this.channel = channel
        diagnosticReader?.close()
        diagnosticReader = diagnostics.register(::diagnosticSnapshot)
        diagnosticUrl = if (channel.stalkerRef == null) channel.url else null
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempt = 0
        playingSince = 0L
        reconnecting = false
        isHdr = false
        forgetSmoothness()
        hlsFallback = if (channel.stalkerRef == null && !com.nuvio.tv.livetv.data.AddonChannels.isRef(channel.url)) {
            LiveStreamFormats.HlsFallback(channel.key, channel.url)
        } else null
        streamUrl = hlsFallback?.source?.url ?: channel.url
        // What an earlier start learned about this link, in either player.
        streamMime = hlsFallback?.source?.mimeType ?: hlsFallback?.rememberedMime()
        formatGuess = 0
        // Panes that start together (opening Multiview, a layout, the VPN coming back) open their
        // streams a moment apart instead of all rushing to load at once.
        val wait = multiviewStartWait()
        if (wait == 0L) { connect(channel); return }
        resolveJob?.cancel()
        val expected = ++generation
        resolving = true
        resolveJob = scope.launch {
            delay(wait)
            if (released || expected != generation) return@launch
            connect(channel)
            player.playWhenReady = wantPlaying && error == null
            onChanged()
        }
    }

    private fun connect(channel: LiveChannel) {
        resolveJob?.cancel()
        mediaPolicy?.retire()
        mediaPolicy = null
        val expected = ++generation
        error = null
        val addon = com.nuvio.tv.livetv.data.AddonChannels.isRef(channel.url)
        resolving = channel.stalkerRef != null || addon
        if (addon) {
            // An add-on channel: its link is asked from the add-on (the next one on a reconnect).
            player.stop()
            player.clearMediaItems()
            onChanged()
            val attempt = reconnectAttempt
            resolveJob = scope.launch {
                try {
                    if (attempt > 0 && attempt % 3 == 0) com.nuvio.tv.livetv.data.AddonChannels.forget(channel)
                    val link = com.nuvio.tv.livetv.data.AddonChannels.pick(channel, attempt)
                    if (released || expected != generation) return@launch
                    resolving = false
                    prepareResolved(channel.copy(url = link.url, headers = link.headers))
                    onChanged()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    if (released || expected != generation) return@launch
                    resolving = false
                    if (!scheduleReconnect("couldn't get the add-on's link")) {
                        fail(com.nuvio.tv.livetv.data.AddonChannels.failureMessage(appContext, failure, channel))
                    }
                }
            }
        } else if (channel.stalkerRef != null) {
            player.stop()
            player.clearMediaItems()
            onChanged()
            resolveJob = scope.launch {
                try {
                    val gateway = EntryPointAccessors.fromApplication(appContext, StalkerPlayerEntryPoint::class.java).stalkerGateway()
                    val stream = gateway.prepare(channel)
                    if (released || expected != generation) { stream.policy.retire(); return@launch }
                    resolving = false
                    mediaPolicy = stream.policy
                    prepareResolved(channel.copy(url = stream.url, headers = stream.headers), stream.policy, stream.mimeType)
                    onChanged()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    if (released || expected != generation) return@launch
                    resolving = false
                    if (!scheduleReconnect("couldn't open the portal stream")) {
                        fail(StalkerGateway.failureMessageRes(failure).resolve(appContext))
                    }
                }
            }
        } else {
            try {
                prepareResolved(channel.copy(url = streamUrl ?: channel.url), mimeType = streamMime)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // Staggered starts and reconnects run outside the session's synchronous catch.
                // Remove any partially installed source before reporting the failure in this pane.
                resolving = false
                player.stop()
                player.clearMediaItems()
                fail("This TV couldn't start this stream. Try another channel.", failure.javaClass.simpleName)
            }
        }
    }

    private fun prepareResolved(channel: LiveChannel, policy: com.nuvio.tv.livetv.stalker.StalkerMediaPolicy? = null, mimeType: String? = null) {
        diagnosticUrl = channel.url
        resolved = channel
        resolvedMime = mimeType
        response = live.paneHandoff(channel, mimeType)
        val media = LiveTvMediaSourceBuilder(
            trackProgressiveHttp = response?.let { it::wrap },
            drm = channel.drm,
            bufferSize = "small",
            observeCaptions = false,
            strictDrm = true,
            requireHttpSources = true,
            forcedMime = mimeType,
            stalkerPolicy = policy,
            continuousTs = channel.sourceId != com.nuvio.tv.livetv.sports.SportsVideos.SOURCE_ID &&
                channel.sourceId != com.nuvio.tv.livetv.sports.SportsAddonSource.SOURCE_ID,
            detectPlaylistAnswer = policy == null && hlsFallback?.mayBePlaylist(channel.url) == true,
        ).build(channel.url, channel.headers, isLive = true)
        player.setMediaSource(live.withAudioSync(media, channel.key))
        player.prepare()
    }

    override fun setAudible(audible: Boolean) {
        if (released) return
        player.setPaneAudible(audible && error == null, large = audible)
    }

    override fun setPlaying(playing: Boolean) {
        if (released) return
        wantPlaying = playing
        player.playWhenReady = playing && error == null
    }

    private var response: com.nuvio.tv.livetv.player.DirectTsHandoff? = null
    private var resolved: LiveChannel? = null
    private var resolvedMime: String? = null

    override fun continueSingle(live: LiveTvPlaybackController, selected: LiveChannel): Boolean {
        if (selected != channel || live !== this.live) return false
        val playing = resolved ?: return false
        if (released || resolving || reconnecting || error != null || !player.canContinue()) return false
        unlink()
        live.continueFromPane(player, selected, playing, mediaPolicy, resolvedMime, hlsFallback, buffer, response)
        mediaPolicy = null
        return true
    }

    private fun unlink() {
        released = true
        diagnosticReader?.close()
        diagnosticReader = null
        player.removeAnalyticsListener(decoderReport)
        MultiviewDecoderReport.openPlayers -= player
        generation++
        reconnectJob?.cancel()
        scope.cancel()
        player.removeListener(listener)
    }

    override fun release() {
        if (released) return
        unlink()
        mediaPolicy?.retire()
        mediaPolicy = null
        player.volume = 0f
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        player.release()
    }

    private fun diagnosticSnapshot(): MultiviewPlaybackDiagnostics.Snapshot {
        val counters = player.videoDecoderCounters
        counters?.ensureUpdated()
        return MultiviewPlaybackDiagnostics.Snapshot(
            player.playbackState, player.playWhenReady, player.isPlaying, player.totalBufferedDuration,
            counters, counters?.renderedOutputBufferCount, counters?.droppedBufferCount,
            VpnPlaybackDiagnostics.playbackSample(diagnosticUrl.orEmpty()),
        )
    }
}

private const val MAX_RECONNECTS = 6
/** Gap between panes that start at the same time. */
private const val START_STAGGER_MS = 350L
/** When the next pane may open its stream (shared by every pane, main thread only). */
private var nextStartAt = 0L
private const val RECOVERED_AFTER_MS = 60_000L

/** How long a pane that starts now waits for the ones before it. */
internal fun multiviewStartWait(): Long {
    val now = SystemClock.elapsedRealtime()
    val wait = (nextStartAt - now).coerceAtLeast(0L)
    nextStartAt = maxOf(now, nextStartAt) + START_STAGGER_MS
    return wait
}

/** A new player as a pane starts out: silent, without subtitles, and sparing with the box's video chip. */
@OptIn(UnstableApi::class)
internal fun ExoPlayer.setUpAsPane() {
    volume = 0f
    playWhenReady = false
    // Panes never ask the TV to change its refresh rate: with several streams of
    // different frame rates on screen they would each pull it their own way.
    videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        // Prefer modest adaptive variants when four hardware decoders share a TV box.
        .setMaxVideoSize(1280, 720)
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        .setAudioOffloadPreferences(
            TrackSelectionParameters.AudioOffloadPreferences.Builder()
                .setAudioOffloadMode(
                    TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
                ).build(),
        )
        .build()
}

/** Gives a pane the sound or takes it away. [large]: the pane being watched, which gets the sharper picture. */
@OptIn(UnstableApi::class)
internal fun ExoPlayer.setPaneAudible(enableAudio: Boolean, large: Boolean) {
    // Volume first silences an old PCM sink before track reselection releases its decoder.
    volume = 0f
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !enableAudio)
        // The others take a smaller version when the stream offers one, which leaves the box's
        // video chip and the connection more room. Streams with only one version (most IPTV
        // channels) are not changed.
        .setMaxVideoSize(if (large) 1280 else 960, if (large) 720 else 540)
        .build()
    if (enableAudio) volume = 1f
}
