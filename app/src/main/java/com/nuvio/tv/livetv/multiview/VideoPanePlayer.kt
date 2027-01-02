package com.nuvio.tv.livetv.multiview

import android.content.Context
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import com.nuvio.stalker.StalkerException
import com.nuvio.tv.R
import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.livetv.lists.ListChannels
import com.nuvio.tv.livetv.lists.isListChannelUrl
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.model.LiveTvLoadReport
import com.nuvio.tv.livetv.player.LiveTvPlaybackController
import com.nuvio.tv.livetv.player.buildPanePlayer
import com.nuvio.tv.livetv.stalker.StalkerGateway
import com.nuvio.tv.livetv.stalker.StalkerMediaPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A pane that can be paused and moved back and forward: a film, an episode, a nuTube video or a recording. */
internal interface SteerablePane {
    fun togglePause()
    fun seekBy(ms: Long)
}

/**
 * Plays a film, an episode, a nuTube video, a recording or a channel made from the viewer's lists in a pane. Unlike a live
 * channel it starts at a place, keeps it, can be paused, and ends.
 */
@OptIn(UnstableApi::class)
internal class VideoPanePlayer(
    context: Context,
    live: LiveTvPlaybackController,
    bufferBytes: Int,
    private val profileId: Int,
    private val onChanged: () -> Unit,
) : VideoPane, SteerablePane {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var channel: LiveChannel? = null
    private var link: PaneLink? = null
    private var opening: Job? = null
    private var released = false
    private var resolving = false
    private var error: String? = null
    private var ended = false
    private var paused = false
    private var wantPlaying = false
    private var tries = 0
    private var retriedLink = false
    private var playingSince = 0L
    /** What was opened is known to be the real thing, not a clip in its place. */
    private var checked = false

    private val steerable: Boolean get() = channel?.isPaneVideo == true && channel?.let { PaneVideos.find(profileId, it.key)?.live } == false

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) { if (!released) onChanged() }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) playingSince = SystemClock.elapsedRealtime()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (released) return
            if (playbackState == Player.STATE_READY) checkOpened()
            else if (playbackState == Player.STATE_ENDED) onEnd()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (!released) onFailure(error)
        }
    }

    override val player: ExoPlayer = live.buildPanePlayer(live.newLiveBuffer(), bufferBytes).apply {
        setUpAsPane()
        addListener(listener)
        MultiviewDecoderReport.openPlayers += this
    }

    override val playback: MultiviewPanePlayback
        get() = MultiviewPanePlayback(
            isBuffering = !released && error == null && !ended && (resolving || player.playbackState == Player.STATE_BUFFERING),
            isPlaying = !released && error == null && player.isPlaying,
            error = error,
            isHdr = !released && MultiviewDecoderReport.isHdr(player.videoFormat),
            isPaused = paused && !ended,
            isEnded = ended,
            isSteerable = !released && steerable,
        )

    init {
        scope.launch {
            while (true) {
                delay(KEEP_EVERY_MS)
                if (player.isPlaying) keepPlace(leaving = false)
            }
        }
    }

    override fun prepare(channel: LiveChannel) {
        this.channel = channel
        paused = PaneVideos.isPaused(profileId, channel.key)
        ended = PaneVideos.isFinished(profileId, channel.key)
        if (!ended) open(null, waitMs = multiviewStartWait())
    }

    private fun open(failed: PaneVideoLinks.Failed?, waitMs: Long = 0L) {
        val channel = channel ?: return
        opening?.cancel()
        link?.policy?.retire()
        link = null
        checked = false
        error = null
        ended = false
        resolving = true
        player.stop()
        player.clearMediaItems()
        onChanged()
        opening = scope.launch {
            delay(waitMs)
            try {
                val found = PaneVideoLinks.open(appContext, profileId, channel, failed)
                if (released) { found.policy?.retire(); return@launch }
                link = found
                if (found.audioLanguages.isNotEmpty()) player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguages(*found.audioLanguages.toTypedArray()).build()
                val source = PaneVideoLinks.source(appContext, found)
                if (found.startMs == null) player.setMediaSource(source) else player.setMediaSource(source, found.startMs)
                resolving = false
                player.prepare()
                player.playWhenReady = wantPlaying && !paused
                onChanged()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                resolving = false
                fail(
                    when (failure) {
                        is PaneVideoUnavailable -> failure.message.orEmpty()
                        is StalkerException -> StalkerGateway.failureMessageRes(failure).resolve(appContext)
                        else -> text(R.string.iptv_multiview_error_start)
                    },
                    failure.javaClass.simpleName,
                )
            }
        }
    }

    /** Playing could start: a clip in place of the film is passed over, and a place known as a part of the whole is found. */
    private fun checkOpened() {
        val link = link ?: return
        val channel = channel ?: return
        if (checked) return
        val length = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
        if (length != null) {
            if (PaneVideoLinks.isStandIn(link, length)) {
                if (!openNext(dead = true)) fail(text(R.string.iptv_pl_no_sources))
                return
            }
            if (channel.url.isListChannelUrl()) ListChannels.reconcileDuration(channel.url, length)
            link.startPart?.let { player.seekTo((length * it).toLong()) }
        }
        checked = true
        if (channel.url.isListChannelUrl()) ListChannels.linkStarted(channel.url)
    }

    private fun onEnd() {
        val channel = channel ?: return
        if (channel.url.isListChannelUrl()) {
            ListChannels.finishOpenedNow(channel.url)
            tries = 0
            open(null)
            return
        }
        keepPlace(leaving = true, ended = true)
        ended = true
        PaneVideos.finish(profileId, channel.key)
        player.stop()
        player.clearMediaItems()
        onChanged()
    }

    private fun onFailure(failure: PlaybackException) {
        keepPlace(leaving = false)
        val code = generateSequence<Throwable>(failure) { it.cause }.take(12)
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        // It played well for a while: the next failure earns fresh tries.
        if (playingSince > 0L && SystemClock.elapsedRealtime() - playingSince >= RECOVERED_MS) { tries = 0; retriedLink = false }
        playingSince = 0L
        LiveTvLoadReport.add("Multiview: ${channel?.name} stopped (${failure.errorCodeName}${code?.let { ", $it" }.orEmpty()})")
        if (code == null && !retriedLink && MultiviewPlaybackErrors.isRetryable(failure)) {
            // A hiccup on the way: the same link again, from where it was.
            retriedLink = true
            player.prepare()
            return
        }
        if (openNext(dead = code in DEAD_CODES)) return
        fail(text(MultiviewPlaybackErrors.describe(failure)), failure.errorCodeName)
    }

    private fun openNext(dead: Boolean): Boolean {
        val url = link?.url ?: return false
        if (++tries > MOST_TRIES) return false
        retriedLink = false
        open(PaneVideoLinks.Failed(url, dead))
        return true
    }

    private fun fail(message: String, code: String? = null) {
        LiveTvLoadReport.add("Multiview: ${channel?.name} couldn't play" + code?.let { " ($it)" }.orEmpty() + ": $message")
        player.stop()
        player.clearMediaItems()
        player.volume = 0f
        player.playWhenReady = false
        error = message
        onChanged()
    }

    private fun text(id: Int) = appContext.withAppLocale().getString(id)

    private fun keepPlace(leaving: Boolean, ended: Boolean = false) {
        val channel = channel ?: return
        // Until what came is known to be the real thing, its place says nothing about the film.
        if (!checked || this.ended || !steerable) return
        PaneVideoPlaces.keep(appContext, profileId, channel, player.currentPosition, player.duration.coerceAtLeast(0L), leaving, ended)
    }

    override fun setAudible(audible: Boolean) {
        if (released) return
        player.setPaneAudible(audible && error == null, large = audible)
        val url = channel?.url ?: return
        if (audible) ListChannels.setWatching(url.takeIf { it.isListChannelUrl() }) else ListChannels.stopWatching(url)
    }

    override fun setPlaying(playing: Boolean) {
        if (released) return
        wantPlaying = playing
        player.playWhenReady = playing && error == null && !paused && !ended
    }

    override fun togglePause() {
        val channel = channel ?: return
        if (released || error != null || !steerable) return
        if (ended) {
            PaneVideos.playAgain(profileId, channel.key)
            tries = 0
            open(null)
            return
        }
        paused = !paused
        PaneVideos.setPaused(profileId, channel.key, paused)
        player.playWhenReady = wantPlaying && !paused
        if (paused) keepPlace(leaving = false)
        onChanged()
    }

    override fun seekBy(ms: Long) {
        if (released || error != null || ended || !steerable || !player.isCurrentMediaItemSeekable) return
        val end = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + ms).coerceIn(0L, (end - 1_000L).coerceAtLeast(0L)))
        keepPlace(leaving = false)
    }

    /** Live TV's full screen plays channels only. */
    override fun continueSingle(live: LiveTvPlaybackController, selected: LiveChannel): Boolean = false

    override fun release() {
        if (released) return
        keepPlace(leaving = true)
        released = true
        channel?.let { ListChannels.stopWatching(it.url) }
        scope.cancel()
        link?.policy?.retire()
        MultiviewDecoderReport.openPlayers -= player
        player.removeListener(listener)
        player.release()
    }

    private companion object {
        const val KEEP_EVERY_MS = 10_000L
        const val RECOVERED_MS = 60_000L
        const val MOST_TRIES = 5
        val DEAD_CODES = setOf(403, 404, 410)
    }
}
