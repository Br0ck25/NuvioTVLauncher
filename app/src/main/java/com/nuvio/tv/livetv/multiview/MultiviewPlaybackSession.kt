package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvLoadReport
import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.player.LiveStreamFormats
import com.nuvio.tv.livetv.player.LiveTvPlaybackController
import com.nuvio.tv.livetv.stalker.StalkerGateway
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.nuvio.tv.ui.screens.settings.MemoryBudget
import com.nuvio.vpn.android.VpnPlaybackProtection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pane presentation contains stable identity and display text, never stream URLs or DRM keys. */
data class MultiviewPaneState(
    val id: Int,
    val channelKey: String? = null,
    val channelName: String? = null,
    val player: Player? = null,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val error: String? = null,
    /** Reconnecting after a drop: the last picture stays up, with only a quiet mark if it takes a while. */
    val isReconnecting: Boolean = false,
    /** A protected (DRM) channel: its picture can only be shown through the TV's video window. */
    val isProtected: Boolean = false,
    /**
     * The picture plays in one of the TV's own video windows (only on boxes known to show several
     * of them, and for protected channels). Otherwise it is drawn with the rest of the screen.
     */
    val inVideoWindow: Boolean = false,
    /** The stream carries HDR; an HDR pane taken full screen uses a video window (see UiPolicy). */
    val isHdr: Boolean = false,
    /**
     * This HDR pane may play in a video window in the grid too: the one trial pane on a box
     * that has not been tried, or a pane on a box that passed its trial. False for every other
     * pane, so normal channels and boxes that failed never change.
     */
    val gridWindow: Boolean = false,
    /** A film or video: paused, played to its end, and whether it can be paused and moved at all. */
    val isPaused: Boolean = false,
    val isEnded: Boolean = false,
    val isSteerable: Boolean = false,
)

data class MultiviewState(
    val layout: MultiviewLayout = MultiviewLayout.TWO,
    val focusedPane: Int = 0,
    val panes: List<MultiviewPaneState> = List(layout.paneCount) { MultiviewPaneState(it) },
    val isForeground: Boolean = false,
    val hasAudioFocus: Boolean = false,
)

/**
 * Screen-owned live playback. An existing live channel can join the session without tuning.
 * Call onForeground/onBackground with the screen lifecycle and release on exit.
 * A background session retains channel choices only, so returning starts fresh at the live edge.
 */
@OptIn(UnstableApi::class)
@MainThread
class MultiviewPlaybackSession(
    context: Context,
    private val live: LiveTvPlaybackController,
    initialLayout: MultiviewLayout = MultiviewLayout.TWO,
    private val mayPlayChannel: (LiveChannel) -> Boolean = { true },
    /** The Live TV "Auto-reconnect" setting: a pane whose stream drops reconnects on its own. */
    autoReconnect: () -> Boolean = { true },
    /**
     * Another channel for a pane whose stream keeps failing: a copy of the same channel from
     * another playlist, or another stream of the same game. [tried] holds keys already tried.
     */
    private val profileId: Int = com.nuvio.tv.core.profile.ActiveProfile.id,
    private val findBackup: (paneId: Int, failed: LiveChannel, tried: Set<String>) -> LiveChannel? = { _, _, _ -> null },
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var released = false
    private val _state = MutableStateFlow(MultiviewState(layout = initialLayout))
    val state: StateFlow<MultiviewState> = _state.asStateFlow()

    /** Backups switched to on their own: they load quietly (no "Loading…") over the last picture. */
    private val quietUntilPlaying = HashSet<String>()

    /** Channel key -> the channels already tried before switching to it (a run of backups). */
    private val backupTried = HashMap<String, Set<String>>()
    private val playbackDiagnostics = MultiviewPlaybackDiagnostics(LiveTvLoadReport::add)

    /**
     * How this box did when an HDR pane tried a video window in the grid: true passed, false
     * failed, null not tried yet (remembered between visits; see MultiviewHdrWindowMemory).
     */
    private var hdrVerdict: Boolean? = MultiviewHdrWindowMemory.verdict(appContext)

    // The one pane on trial right now, and the frames it had shown when the trial started.
    private var trialPaneId: Int? = null
    private var trialCounters: androidx.media3.exoplayer.DecoderCounters? = null
    private var trialStartShown = 0
    private var trialStartSkipped = 0
    private var trialLastShown = 0
    private var trialLastSkipped = 0
    private var trialPlayedMs = 0L
    private var trialTickPosted = false
    private val trialTick = object : Runnable {
        override fun run() {
            trialTickPosted = false
            if (released) return
            checkTrial()
            if (trialPaneId != null && !trialTickPosted) {
                trialTickPosted = true
                mainHandler.postDelayed(this, TRIAL_TICK_MS)
            }
        }
    }

    private var opening: LivePane? = null

    // Pin the existing player across route disposal. The normal allowed-channel checks must
    // still succeed before it is visible or audible. Never hold an unclaimed stream indefinitely.
    internal fun offerLivePlayer(key: String?) = onMain {
        if (key != null && live.canShareLivePlayer(key)) {
            opening = LivePane(live, live.attach(), ::publishState)
            mainHandler.postDelayed({ discardOpening() }, 2_500L)
        } else live.releaseNow()
    }

    private fun discardOpening() {
        opening?.release()
        opening = null
    }

    private val core: MultiviewSessionCore = MultiviewSessionCore(
        initialLayout = initialLayout,
        totalBufferBytes = MultiviewBufferBudget.totalBytes(MemoryBudget.heapMb),
        audioFocus = AndroidMultiviewAudioFocus(appContext),
        createPlayer = { id, bufferBytes, changed ->
            if (paneChannel(id)?.let(PaneVideoLinks::finds) == true) VideoPanePlayer(appContext, live, bufferBytes, profileId, changed)
            else AndroidMultiviewPanePlayer(appContext, live, bufferBytes, changed, autoReconnect, ::switchToBackup, playbackDiagnostics)
        },
        reusePlayer = { id, channel ->
            val candidate = opening
            if (id != 0 || candidate == null) null
            else if (candidate.matches(channel)) {
                opening = null
                candidate
            } else {
                discardOpening()
                null
            }
        },
        onChanged = ::publishState,
        startFailedMessage = { appContext.withAppLocale().getString(R.string.iptv_multiview_error_start) },
        mayPlayChannel = mayPlayChannel,
        onSetupFailed = ::reportSetupFailure,
        setupErrorText = { appContext.getString(R.string.iptv_multiview_couldnt_start) },
    )

    /**
     * A pane that failed before its stream started used to show "Stream unavailable" with nothing
     * in the report. Says what failed and where; only our own messages are written out, never a
     * provider's, and the link is masked.
     */
    private fun reportSetupFailure(paneId: Int, channel: LiveChannel, failure: Exception) {
        fun name(t: Throwable) = t.javaClass.simpleName.ifEmpty { t.javaClass.name }
        val ours = failure is IllegalArgumentException || failure is IllegalStateException
        val where = failure.stackTrace.take(3).joinToString(" < ") {
            "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}"
        }
        val cause = failure.cause?.takeIf { it !== failure }?.let { ", caused by ${name(it)}" }.orEmpty()
        LiveTvLoadReport.add(
            "Multiview: ${channel.name} couldn't start in P${paneId + 1} (${name(failure)}" +
                (if (ours) failure.message?.let { ": $it" }.orEmpty() else "") + cause + ")" +
                (if (where.isNotEmpty()) " at $where" else "") +
                (if (channel.stalkerRef == null) " · ${LiveStreamFormats.redact(channel.url)}" else "")
        )
    }

    // Closing this subscription matters: sessions are short lived, unlike the single player.
    private val vpnSubscription = VpnPlaybackProtection.observeSettings {
        mainHandler.post { if (!released) { discardOpening(); core.restartPlayers() } }
    }

    // The VPN stopped carrying traffic and works again: panes that stalled or gave up start over.
    private val vpnRecovery = VpnPlaybackProtection.observeConnectionRecovered {
        if (released) return@observeConnectionRecovered
        LiveTvLoadReport.add("Multiview: the VPN works again; restarting panes that stopped")
        core.restartStoppedPanes()
    }

    // How hot the box is, while Multiview is open: a box that heats up slows its chip down.
    private val heatWatch = MultiviewBoxHeat.watch(appContext)

    fun setLayout(layout: MultiviewLayout) = onMain { core.setLayout(layout) }
    fun assignChannel(paneId: Int, channel: LiveChannel) = onMain { core.assignChannel(paneId, channel) }
    fun clearPane(paneId: Int) = onMain { core.clearPane(paneId) }
    fun makePrimary(paneId: Int): Boolean {
        checkMainThread()
        return core.makePrimary(paneId)
    }
    fun removePane(paneId: Int) = onMain { core.removePane(paneId) }
    fun focusPane(paneId: Int) = onMain { core.focusPane(paneId) }
    fun retryPane(paneId: Int) = onMain { core.retryPane(paneId) }
    fun togglePause(paneId: Int) = onMain { (core.playerAt(paneId) as? SteerablePane)?.togglePause() }
    fun seekBy(paneId: Int, ms: Long) = onMain { (core.playerAt(paneId) as? SteerablePane)?.seekBy(ms) }

    private fun paneChannel(id: Int): LiveChannel? = core.channelAt(id)
    fun validateAllowedChannels(allowed: List<LiveChannel>) = onMain { core.validateAllowedChannels(allowed) }
    fun onForeground() = onMain { core.onForeground() }
    fun onBackground() = onMain { discardOpening(); core.onBackground() }

    internal fun returnPane(): Int? = core.returnPane()

    /** Relinquish audio focus and close the other streams before returning the selected one. */
    internal fun finish(id: Int?) {
        checkMainThread()
        val channel = id?.let(core::channelAt)
        val selected = id?.let(core::takeForSingle) as? VideoPane
        release()
        if (selected != null && (channel == null || !selected.continueSingle(live, channel))) selected.release()
    }

    /** Called by a pane whose stream keeps failing: play a backup there; false when there is none. */
    private fun switchToBackup(player: MultiviewPanePlayer, failed: LiveChannel): Boolean {
        if (released) return false
        val paneId = (0 until core.layout.paneCount).firstOrNull { core.playerAt(it) === player } ?: return false
        val tried = HashSet(backupTried[failed.key].orEmpty()).apply { add(failed.key) }
        var pick: LiveChannel? = null
        repeat(8) {
            if (pick != null) return@repeat
            val next = runCatching { findBackup(paneId, failed, tried) }.getOrNull() ?: return@repeat
            if (next.key in tried) return@repeat
            if (mayPlayChannel(next)) pick = next else tried += next.key
        }
        val backup = pick ?: return false
        backupTried[backup.key] = tried
        quietUntilPlaying += backup.key
        LiveTvLoadReport.add("Multiview: ${failed.name} won't play: switched P${paneId + 1} to ${backup.name} (${backup.group})")
        // Not from inside the failing player's own callback: it is released by the switch.
        mainHandler.post {
            if (released) return@post
            val currentPane = (0 until core.layout.paneCount).firstOrNull { core.playerAt(it) === player } ?: return@post
            if (core.channelAt(currentPane)?.key == failed.key) core.assignChannel(currentPane, backup)
        }
        return true
    }

    fun release() {
        checkMainThread()
        if (released) return
        released = true
        vpnSubscription.close()
        vpnRecovery.close()
        heatWatch.close()
        mainHandler.removeCallbacksAndMessages(null)
        discardOpening()
        core.release()
    }

    private inline fun onMain(action: () -> Unit) {
        checkMainThread()
        if (!released) action()
    }

    private fun checkMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) { "Multiview playback requires the main thread" }
    }

    private fun publishState() {
        // Which panes could try a video window in the grid: HDR, not already in one, playing
        // without an error, on a box not known to have too few windows. The session picks who
        // actually gets one (one trial at a time, at most two on a proven box), so panes never
        // each guess on their own.
        val eligible = (0 until core.layout.paneCount).filter { id ->
            val channel = core.channelAt(id)
            val playback = core.playbackAt(id)
            channel != null && playback.isHdr && playback.error == null &&
                !MultiviewVideoWindows.inVideoWindow(channel.drm != null) &&
                !MultiviewVideoWindows.fewVideoWindows
        }
        val gridWindows = multiviewHdrGridWindows(
            eligible, proven = hdrVerdict == true, failed = hdrVerdict == false,
        )
        // On a box that has not been tried, the one grid window is the trial pane. If it stops
        // being eligible (channel changed, error), the trial is called off with no verdict.
        val trial = if (hdrVerdict == null) gridWindows.firstOrNull() else null
        if (trial != trialPaneId) {
            trialPaneId = trial
            trialCounters = null
            trialPlayedMs = 0L
            if (trial != null) {
                core.channelAt(trial)?.let { ch ->
                    LiveTvLoadReport.add(
                        "Multiview: trying the TV's video window for ${ch.name} (HDR) in the grid; " +
                            "if the picture goes black or choppy it will switch back on its own"
                    )
                }
                if (!trialTickPosted) {
                    trialTickPosted = true
                    mainHandler.postDelayed(trialTick, TRIAL_TICK_MS)
                }
            }
        }
        _state.value = MultiviewState(
            layout = core.layout,
            focusedPane = core.focusedPane,
            isForeground = core.isForeground,
            hasAudioFocus = core.hasAudioFocus,
            panes = List(core.layout.paneCount) { id ->
                val channel = core.channelAt(id)
                var playback = core.playbackAt(id)
                if (channel != null && channel.key in quietUntilPlaying) {
                    if (playback.isPlaying || playback.error != null) quietUntilPlaying -= channel.key
                    else if (playback.isBuffering) playback = playback.copy(isBuffering = false, isReconnecting = true)
                }
                MultiviewPaneState(
                    id = id,
                    channelKey = channel?.key,
                    channelName = channel?.name,
                    player = (core.playerAt(id) as? VideoPane)?.player,
                    isBuffering = playback.isBuffering,
                    isPlaying = playback.isPlaying,
                    error = playback.error,
                    isReconnecting = playback.isReconnecting,
                    isProtected = channel?.drm != null,
                    inVideoWindow = MultiviewVideoWindows.inVideoWindow(channel?.drm != null),
                    isHdr = playback.isHdr,
                    gridWindow = id in gridWindows,
                    isPaused = playback.isPaused,
                    isEnded = playback.isEnded,
                    isSteerable = playback.isSteerable,
                )
            },
        )
    }

    /**
     * Watches the trial pane once a second while it plays. Only playing time counts, so a pane
     * still loading (or put away behind a full-screen one) is not judged. A verdict is
     * remembered for this box either way, so the trial happens once, not every visit.
     */
    private fun checkTrial() {
        val paneId = trialPaneId ?: return
        val playback = core.playbackAt(paneId)
        if (!playback.isPlaying || playback.error != null) return
        val player = (core.playerAt(paneId) as? VideoPane)?.player ?: return
        val counters = player.videoDecoderCounters ?: return
        counters.ensureUpdated()
        if (counters !== trialCounters) {
            // First look (or the decoder was remade): start counting from here.
            trialCounters = counters
            trialStartShown = counters.renderedOutputBufferCount
            trialStartSkipped = counters.droppedBufferCount
            trialLastShown = trialStartShown
            trialLastSkipped = trialStartSkipped
            trialPlayedMs = 0L
            return
        }
        // A second with no frames made at all (buffering, or put away behind a full-screen
        // pane) is not playing time and does not count against the trial.
        if (counters.renderedOutputBufferCount == trialLastShown &&
            counters.droppedBufferCount == trialLastSkipped
        ) return
        trialLastShown = counters.renderedOutputBufferCount
        trialLastSkipped = counters.droppedBufferCount
        trialPlayedMs += TRIAL_TICK_MS
        val shown = (counters.renderedOutputBufferCount - trialStartShown).coerceAtLeast(0)
        val skipped = (counters.droppedBufferCount - trialStartSkipped).coerceAtLeast(0)
        val streamRate = player.videoFormat?.frameRate?.takeIf { it > 0f }
        when (multiviewTrialVerdict(shown, skipped, trialPlayedMs, streamRate)) {
            MultiviewTrialVerdict.KEEP_WATCHING -> Unit
            MultiviewTrialVerdict.PASSED -> finishTrial(paneId, passed = true, shown = shown)
            MultiviewTrialVerdict.FAILED_BLACK -> finishTrial(paneId, passed = false, shown = shown, black = true)
            MultiviewTrialVerdict.FAILED_CHOPPY -> finishTrial(paneId, passed = false, shown = shown, black = false)
        }
    }

    /** Ends the trial: remembers the verdict for this box and republishes, which moves the pane. */
    private fun finishTrial(paneId: Int, passed: Boolean, shown: Int, black: Boolean = false) {
        val name = core.channelAt(paneId)?.name ?: "the HDR channel"
        hdrVerdict = passed
        trialPaneId = null
        trialCounters = null
        if (passed) {
            MultiviewHdrWindowMemory.rememberPassed(appContext)
            LiveTvLoadReport.add(
                "Multiview: $name (HDR) plays smoothly in the TV's video window; " +
                    "this box will use video windows for HDR panes in the grid"
            )
        } else {
            MultiviewHdrWindowMemory.rememberFailed(appContext)
            val perSecond = if (trialPlayedMs > 0L) Math.round(shown * 1000f / trialPlayedMs) else 0
            LiveTvLoadReport.add(
                if (black) {
                    "Multiview: $name (HDR) showed no picture in the TV's video window; " +
                        "switched back to drawing with the screen and remembered for this box"
                } else {
                    "Multiview: $name (HDR) was choppy in the TV's video window " +
                        "(showed $perSecond frames a second); switched back to drawing with the " +
                        "screen and remembered for this box"
                }
            )
        }
        publishState()
    }
}

/** How often the HDR grid trial looks at the trial pane's frames (only while a trial runs). */
private const val TRIAL_TICK_MS = 1_000L

@EntryPoint
@InstallIn(SingletonComponent::class)
interface StalkerPlayerEntryPoint {
    fun stalkerGateway(): StalkerGateway
}

/** The Android request belongs to the whole session; individual panes never request focus. */
private class AndroidMultiviewAudioFocus(context: Context) : MultiviewAudioFocus {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var listener: AudioManager.OnAudioFocusChangeListener? = null
    private var focusRequest: AudioFocusRequest? = null

    override fun request(onFocusChanged: (Boolean) -> Unit): Boolean {
        abandon()
        val nextListener = AudioManager.OnAudioFocusChangeListener { change ->
            // Pause even for ducking; never leave a different pane quietly audible.
            onFocusChanged(change == AudioManager.AUDIOFOCUS_GAIN)
        }
        listener = nextListener
        val result = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE)
                            .build(),
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .setWillPauseWhenDucked(true)
                    .setOnAudioFocusChangeListener(nextListener, handler)
                    .build()
                focusRequest = request
                manager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(nextListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    override fun abandon() {
        val old = listener ?: return
        listener = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { manager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(old)
        }
        focusRequest = null
    }
}

/** Provider failures are deliberately described using codes only, never exception messages. */
internal object MultiviewPlaybackErrors {
    /**
     * Worth reconnecting: dropped connections, timeouts, provider hiccups and connection limits
     * (another stream may free up). Not refused/missing streams, protected channels or decoders.
     */
    fun isRetryable(error: PlaybackException): Boolean {
        var cause: Throwable? = error
        repeat(12) {
            val current = cause ?: return@repeat
            if (current is HttpDataSource.InvalidResponseCodeException) {
                return when (current.responseCode) {
                    401, 403, 404, 410 -> false
                    else -> true
                }
            }
            cause = current.cause
        }
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_UNSPECIFIED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            // The TV took this pane's decoder away for a moment (another pane or app needed it).
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED -> true
            else -> false
        }
    }


    /** The message to show, a string resource. */
    @androidx.annotation.StringRes
    fun describe(error: PlaybackException): Int {
        var cause: Throwable? = error
        repeat(12) {
            val current = cause ?: return@repeat
            if (current is HttpDataSource.InvalidResponseCodeException) {
                return when (current.responseCode) {
                    401, 403 -> R.string.iptv_multiview_error_refused
                    429, 456, 458, 509 -> R.string.iptv_multiview_error_limit
                    404 -> R.string.iptv_multiview_error_gone
                    in 500..599 -> R.string.iptv_multiview_error_provider_trouble
                    else -> R.string.iptv_multiview_error_provider_failed
                }
            }
            cause = current.cause
        }
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ->
                R.string.iptv_multiview_error_decode
            PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR,
            PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED,
            PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED,
            PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR,
            PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION,
            PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED,
            PlaybackException.ERROR_CODE_DRM_LICENSE_EXPIRED ->
                R.string.iptv_multiview_error_drm
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                R.string.iptv_multiview_error_unreachable
            else -> R.string.iptv_multiview_error_failed
        }
    }
}
