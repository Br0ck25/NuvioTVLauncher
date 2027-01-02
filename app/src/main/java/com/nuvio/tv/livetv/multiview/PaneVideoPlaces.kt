package com.nuvio.tv.livetv.multiview

import android.content.Context
import com.nuvio.tv.core.profile.ActiveProfile
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.ondemand.OnDemandEntryPoint
import com.nuvio.tv.livetv.record.RecordingResume
import com.nuvio.tv.youtube.YouTubeProgress
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps how far a pane's video got where the full-screen players keep it, so it goes on from there anywhere. */
internal object PaneVideoPlaces {
    private const val LEAST_MS = 1_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Saves are written in the order they were made: a late one must not put an older place back. */
    private val order = Mutex()

    /** [leaving]: the pane closes or the video ended, so other devices and trackers are told too. */
    fun keep(context: Context, profileId: Int, channel: LiveChannel, positionMs: Long, durationMs: Long, leaving: Boolean, ended: Boolean = false) {
        val picked = PaneVideos.find(profileId, channel.key)?.takeUnless { it.live } ?: return
        if (ended) PaneVideos.finish(profileId, channel.key)
        else if (positionMs >= LEAST_MS) PaneVideos.keepPlace(profileId, channel.key, positionMs)
        // What was picked before another profile took over is not that one's.
        if (positionMs < LEAST_MS || ActiveProfile.id != profileId) return
        when (picked.kind) {
            PaneVideo.Kind.RECORDING -> RecordingResume.save(context, RecordingResume.contentIdFor(picked.id), positionMs, durationMs)
            PaneVideo.Kind.NUTUBE -> {
                val id = YouTubeProgress.ID_PREFIX + picked.id
                RecordingResume.save(context, id, positionMs, durationMs)
                YouTubeProgress.record(context, id, positionMs, durationMs, picked.name, picked.line, picked.picture)
            }
            PaneVideo.Kind.TITLE -> {
                val video = PaneVideos.episode(profileId, channel.key) ?: picked
                if (video.isWholeShow || durationMs <= 0L) return
                scope.launch {
                    try {
                        order.withLock { saveTitle(context, profileId, channel.key, video, positionMs, durationMs, leaving, ended) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("Multiview", "a pane's place couldn't be saved", e)
                    }
                }
            }
        }
    }

    private suspend fun saveTitle(context: Context, profileId: Int, paneKey: String, video: PaneVideo, positionMs: Long, durationMs: Long, leaving: Boolean, ended: Boolean) {
        // Adult titles never land in Continue Watching (OnDemandAdultGuard).
        video.providerUid?.let { uid ->
            val repository = EntryPointAccessors.fromApplication(context.applicationContext, OnDemandEntryPoint::class.java).onDemandRepository()
            val item = repository.itemByUid(uid) ?: return
            if (repository.isAdult(item)) return
        }
        val repository = paneVideoEntryPoint(context).watchProgressRepository()
        val videoId = video.videoId ?: video.id
        val progress = WatchProgress(
            contentId = repository.normalizeParentContentId(video.id, videoId, profileId), contentType = video.type, name = video.name,
            poster = video.picture, backdrop = video.backdrop, logo = video.logo, videoId = videoId, season = video.season, episode = video.episode,
            episodeTitle = video.episodeName, position = if (ended) durationMs else positionMs, duration = durationMs, lastWatched = System.currentTimeMillis(),
        )
        if (!progress.isCompleted()) repository.saveProgress(progress, profileId, syncRemote = leaving)
        // Only once, as it closes or ends: each call is a watch of its own to the trackers.
        else if (leaving && PaneVideos.countWatched(profileId, paneKey)) repository.markAsCompleted(progress, profileId)
    }
}
