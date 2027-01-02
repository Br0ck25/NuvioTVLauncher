package com.nuvio.tv.livetv.multiview

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import com.nuvio.stalker.StalkerPlaybackLocator
import com.nuvio.tv.R
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.data.local.AudioLanguageOption
import com.nuvio.tv.data.local.WatchedItemsPreferences
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import com.nuvio.tv.livetv.lists.ChannelLink
import com.nuvio.tv.livetv.lists.ListChannelLinks
import com.nuvio.tv.livetv.lists.ListChannelTimeline
import com.nuvio.tv.livetv.lists.ListChannels
import com.nuvio.tv.livetv.lists.ListChannelsEntryPoint
import com.nuvio.tv.livetv.lists.ListSlot
import com.nuvio.tv.livetv.lists.isListChannelUrl
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.ondemand.OnDemandEntryPoint
import com.nuvio.tv.livetv.ondemand.OnDemandPlay
import com.nuvio.tv.livetv.ondemand.OnDemandResume
import com.nuvio.tv.livetv.ondemand.VodKind
import com.nuvio.tv.livetv.record.LiveTvRecorder
import com.nuvio.tv.livetv.record.RecordingResume
import com.nuvio.tv.livetv.stalker.StalkerMediaPolicy
import com.nuvio.tv.ui.screens.player.PlayerMediaSourceFactory
import com.nuvio.tv.ui.screens.player.resolveDeviceAudioLanguages
import com.nuvio.tv.ui.screens.player.resolvePreferredAudioLanguages
import com.nuvio.tv.youtube.NuTubeSabr
import com.nuvio.tv.youtube.NuTubeStreamRefresh
import com.nuvio.tv.youtube.YouTubeProgress
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface PaneVideoEntryPoint {
    fun watchProgressRepository(): WatchProgressRepository
    fun watchedItems(): WatchedItemsPreferences
    fun libraryRepository(): LibraryRepository
    fun metaRepository(): MetaRepository
    fun recorder(): LiveTvRecorder
}

internal fun paneVideoEntryPoint(context: Context): PaneVideoEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, PaneVideoEntryPoint::class.java)

/** Why a pane can't play what was picked, in words for the viewer. */
internal class PaneVideoUnavailable(message: String) : Exception(message)

/** Where a pane's video plays from. */
internal class PaneLink(
    val url: String,
    val headers: Map<String, String>,
    /** Where it starts; null for what plays at the live edge. */
    val startMs: Long?,
    /** A place known only as a part of the whole (0 to 1), until the length is known. */
    val startPart: Float? = null,
    val policy: StalkerMediaPolicy? = null,
    val mime: String? = null,
    val audioLanguages: List<String> = emptyList(),
    /** What was looked for, to tell a stand-in clip from the real thing. */
    val slot: ListSlot? = null,
)

/**
 * Finds what a pane plays when it isn't a plain channel: a film or episode from the provider's copy or the viewer's add-ons,
 * a nuTube video, a recording, or what is on now on a channel made from the viewer's lists.
 */
internal object PaneVideoLinks {
    /** How a link failed, when another is asked for. */
    class Failed(val url: String, val dead: Boolean)

    private const val NUTUBE_WAIT_MS = 8_000L
    /** Only tells a film from a "being downloaded" clip: the real length isn't known beforehand. */
    private const val ASSUMED_LENGTH_MS = 60 * 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var app: Context? = null
    private val titles by lazy {
        ListChannelLinks(scope, { app }, { EntryPointAccessors.fromApplication(app!!, ListChannelsEntryPoint::class.java) }, { null }, { _, _ -> })
    }

    /** Whether [channel]'s link is looked for here when its pane opens. */
    fun finds(channel: LiveChannel): Boolean = channel.isPaneVideo || channel.url.isListChannelUrl()

    /** The link for [channel], or the next one after [failed]. Throws [PaneVideoUnavailable] when there is none. */
    suspend fun open(context: Context, profileId: Int, channel: LiveChannel, failed: Failed?): PaneLink = withContext(Dispatchers.IO) {
        app = context.applicationContext
        if (channel.url.isListChannelUrl()) return@withContext listChannel(context, channel, failed)
        val video = PaneVideos.find(profileId, channel.key) ?: unavailable(context, R.string.iptv_multiview_error_failed)
        val link = when (video.kind) {
            PaneVideo.Kind.NUTUBE -> nuTube(context, video, failed)
            PaneVideo.Kind.RECORDING -> recording(context, video, failed)
            PaneVideo.Kind.TITLE -> title(context, profileId, channel.key, video, failed)
        }
        val kept = PaneVideos.place(profileId, channel.key)
        if (kept == null || video.live) link
        else PaneLink(link.url, link.headers, kept, null, link.policy, link.mime, link.audioLanguages, link.slot)
    }

    @OptIn(UnstableApi::class)
    fun source(context: Context, link: PaneLink): MediaSource = PlayerMediaSourceFactory(context.applicationContext).apply {
        // Several panes share the connection and the box's memory: one connection each, and nothing kept on disk.
        useParallelConnections = false
        vodCacheEnabled = false
        stalkerMediaPolicy = link.policy
    }.createMediaSource(context, link.url, link.headers, mimeTypeOverride = link.mime)

    private fun unavailable(context: Context, text: Int): Nothing = throw PaneVideoUnavailable(context.withAppLocale().getString(text))

    private suspend fun listChannel(context: Context, channel: LiveChannel, failed: Failed?): PaneLink {
        val found = (if (failed == null) null else ListChannels.nextLink(channel, failed.dead)) ?: try {
            if (failed != null) ListChannels.forgetLinks(channel.url)
            ListChannels.resolve(channel)
        } catch (e: com.nuvio.tv.livetv.lists.ListChannelUnavailableException) {
            throw PaneVideoUnavailable(
                com.nuvio.tv.core.util.KnownText.of(context.withAppLocale(), e.message.orEmpty())
                    .ifBlank { context.withAppLocale().getString(R.string.iptv_pl_no_sources) }
            )
        }
        if (found.url.startsWith("torrent://")) unavailable(context, R.string.multiview_torrent_only)
        return PaneLink(found.url, found.headers, ListChannels.startOffsetMs(channel.url), audioLanguages = audioLanguages(context), slot = ListChannels.openedSlot(channel.url))
    }

    private suspend fun nuTube(context: Context, video: PaneVideo, failed: Failed?): PaneLink {
        // Multiview opened from Live TV may be the first to need nuTube: its page's model is made just then.
        var waited = 0L
        while (!NuTubeStreamRefresh.isReady && waited < NUTUBE_WAIT_MS) { delay(100); waited += 100 }
        val found = when {
            failed == null -> NuTubeStreamRefresh.lookup(video.id, plain = video.live)?.getOrNull()
            NuTubeSabr.videoIdOf(failed.url) != null -> NuTubeStreamRefresh.leaveSabr(video.id)
            NuTubeStreamRefresh.takeAttempt(video.id) -> NuTubeStreamRefresh.refresh(video.id)
            else -> null
        } ?: unavailable(context, R.string.youtube_continue_unavailable)
        val place = RecordingResume.load(context, YouTubeProgress.ID_PREFIX + video.id)?.first
        return PaneLink(found.url, found.headers, if (video.live || found.isLive) null else place ?: 0L)
    }

    private fun recording(context: Context, video: PaneVideo, failed: Failed?): PaneLink {
        val recorder = paneVideoEntryPoint(context).recorder()
        // Asked again each time: a recording can be deleted, or locked, while Multiview is open.
        val recording = recorder.openRecordings.value.firstOrNull { it.id == video.id }
        if (recording == null || failed?.dead == true || !recorder.playlistFile(recording).isFile) unavailable(context, R.string.iptv_multiview_error_gone)
        return PaneLink(recorder.playUrl(recording), emptyMap(), RecordingResume.load(context, RecordingResume.contentIdFor(recording.id))?.first ?: 0L)
    }

    private suspend fun title(context: Context, profileId: Int, paneKey: String, picked: PaneVideo, failed: Failed?): PaneLink {
        val video = if (!picked.isWholeShow) picked else {
            PaneVideos.episode(profileId, paneKey) ?: (episodeOf(context, profileId, picked) ?: unavailable(context, R.string.iptv_pl_no_sources))
                .also { withContext(Dispatchers.Main) { PaneVideos.setEpisode(profileId, paneKey, it) } }
        }
        val saved = paneVideoEntryPoint(context).watchProgressRepository().let {
            if (video.season != null && video.episode != null) it.getEpisodeProgress(video.id, video.season, video.episode, profileId) else it.getProgress(video.id, profileId)
        }.first()?.takeUnless { it.isCompleted() }
        val languages = audioLanguages(context)
        val part = saved?.progressPercent?.takeIf { saved.position <= 0L }?.let { it / 100f }
        fun link(url: String, headers: Map<String, String>, slot: ListSlot?, policy: StalkerMediaPolicy? = null, mime: String? = null) =
            PaneLink(url, headers, saved?.position ?: 0L, part, policy, mime, languages, slot)

        val uid = video.providerUid
        if (uid != null || (failed == null && OnDemandPlay.playDirect(context))) {
            val copy = when {
                failed != null -> null
                uid != null -> OnDemandPlay.resolve(context, uid, video.season, video.episode, preferDownload = true)
                else -> OnDemandResume.resolve(context, video.id, video.type, video.season, video.episode)
            }
            if (copy != null) {
                val portal = StalkerPlaybackLocator.decode(copy.url) ?: return link(copy.url, emptyMap(), null)
                val stream = EntryPointAccessors.fromApplication(context.applicationContext, StalkerPlayerEntryPoint::class.java)
                    .stalkerGateway().prepare(portal.sourceId, portal.stream)
                return link(stream.url, stream.headers, null, stream.policy, stream.mimeType)
            }
            if (uid != null) unavailable(context, R.string.iptv_pl_no_sources)
        }
        val slot = slotOf(video)
        val found: ChannelLink = (if (failed == null) titles.find(slot) ?: titles.awaitFetched(slot) else titles.next(slot, failed.dead))
            ?: unavailable(context, R.string.iptv_pl_no_sources)
        val url = found.url ?: unavailable(context, R.string.multiview_torrent_only)
        return link(url, found.headers, slot)
    }

    private fun slotOf(video: PaneVideo) = ListSlot(
        itemId = video.id, itemType = video.type, videoId = video.videoId ?: video.id, season = video.season, episode = video.episode,
        title = video.name, description = null, image = video.picture, startMs = 0L, endMs = ASSUMED_LENGTH_MS,
    )

    /** The episode a whole show plays: see [nextPaneEpisode]. */
    private suspend fun episodeOf(context: Context, profileId: Int, show: PaneVideo): PaneVideo? {
        val entry = paneVideoEntryPoint(context)
        val uid = show.providerUid
        val episodes = if (uid != null) {
            val repository = EntryPointAccessors.fromApplication(context.applicationContext, OnDemandEntryPoint::class.java).onDemandRepository()
            val item = repository.itemByUid(uid)?.takeIf { it.kind == VodKind.SERIES } ?: return null
            repository.info(item)?.episodes.orEmpty().map { PaneEpisode(it.season, it.episode, it.id, it.title) }
        } else {
            val answer = entry.metaRepository().getMetaFromAllAddons(show.type, show.id).first { it !is NetworkResult.Loading }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            (answer as? NetworkResult.Success)?.data?.videos.orEmpty()
                .filter { it.available != false && (it.released?.take(10)?.takeIf { day -> day.length == 10 } ?: "") <= today }
                .mapNotNull { PaneEpisode(it.season ?: return@mapNotNull null, it.episode ?: return@mapNotNull null, it.id, it.title) }
        }.distinctBy { it.season to it.episode }.sortedWith(compareBy({ it.season }, { it.episode }))
        val progress = entry.watchProgressRepository().getAllEpisodeProgress(show.id, profileId).first()
        val watched = runCatching { entry.watchedItems().getWatchedEpisodesForContent(show.id).first() }.getOrDefault(emptySet())
        val next = nextPaneEpisode(episodes, progress, watched) ?: return null
        return show.copy(
            videoId = next.id, season = next.season, episode = next.episode, episodeName = next.name,
            line = PaneVideo.episodeLine(next.season, next.episode, next.name),
        )
    }

    private suspend fun audioLanguages(context: Context): List<String> {
        val settings = EntryPointAccessors.fromApplication(context.applicationContext, ListChannelsEntryPoint::class.java).playerSettings().playerSettings.first()
        return if (settings.preferredAudioLanguage == AudioLanguageOption.ORIGINAL) emptyList()
        else resolvePreferredAudioLanguages(settings.preferredAudioLanguage, settings.secondaryPreferredAudioLanguage, resolveDeviceAudioLanguages())
    }

    /** A clip of a minute came in place of the film or programme ("being downloaded", "link expired"). */
    fun isStandIn(link: PaneLink, durationMs: Long): Boolean = ListChannelTimeline.isStandIn(durationMs, link.slot)
}
