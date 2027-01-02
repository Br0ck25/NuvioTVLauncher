package com.nuvio.tv.livetv.multiview

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateMapOf
import com.nuvio.tv.core.player.QueuedTitle
import com.nuvio.tv.core.player.WatchQueue
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.domain.model.isSeriesLikeType
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.ondemand.VodHomeIds
import com.nuvio.tv.livetv.record.LiveTvRecording
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What a Multiview pane can play besides a channel: a film or show, a nuTube video or a recording. */
@Immutable
internal data class PaneVideo(
    val kind: Kind,
    /** The title's id, the nuTube video's or the recording's. */
    val id: String,
    val name: String,
    val picture: String? = null,
    /** A line under the name in the picker: the episode, the nuTube channel, the channel it was recorded from. */
    val line: String? = null,
    /** Films and shows: the type their sources are asked for. */
    val type: String = "",
    /** Set for one episode; without it a show plays its next one. */
    val videoId: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeName: String? = null,
    val backdrop: String? = null,
    val logo: String? = null,
    /** A live nuTube stream: it has no place to keep. */
    val live: Boolean = false,
) {
    enum class Kind { TITLE, NUTUBE, RECORDING }

    val key: String get() = PREFIX + kind.name.lowercase() + ":" + id + (videoId?.let { "|$it" } ?: "")

    val isWholeShow: Boolean get() = kind == Kind.TITLE && videoId == null && isSeriesLikeType(type)

    /** The pane works with channels: this one stands for the video, and its link is looked for when it opens. */
    fun asChannel(): LiveChannel = LiveChannel(
        key = key, sourceId = SOURCE_ID, sourceName = "", name = name, tvgId = null, tvgName = null, logo = picture,
        groupId = SOURCE_ID, group = line.orEmpty(), number = 0, url = URL_SCHEME + key,
    )

    companion object {
        private const val PREFIX = "pane:"
        private const val URL_SCHEME = "nuvio-pane://"
        const val SOURCE_ID = "multiview-video"

        fun isKey(key: String?): Boolean = key?.startsWith(PREFIX) == true

        fun isNuTube(key: String?): Boolean = key?.startsWith(PREFIX + Kind.NUTUBE.name.lowercase()) == true

        /** [item] for a pane, or null for what isn't a film or show. */
        fun of(item: MetaPreview): PaneVideo? = if (!canPlay(item.id, item.apiType)) null else PaneVideo(
            Kind.TITLE, item.id, item.name, item.poster, type = item.apiType, backdrop = item.background, logo = item.logo,
        )

        fun of(saved: LibraryEntry): PaneVideo? = if (!canPlay(saved.id, saved.type)) null else PaneVideo(
            Kind.TITLE, saved.id, saved.name, saved.poster, line = saved.releaseInfo, type = saved.type, backdrop = saved.background, logo = saved.logo,
        )

        /** A Continue Watching card: the film, the episode it is at, or the one that comes next. */
        fun of(card: ContinueWatchingItem): PaneVideo? = when (card) {
            is ContinueWatchingItem.InProgress -> of(card.progress)
            is ContinueWatchingItem.NextUp -> card.info.let {
                if (!canPlay(it.contentId, it.contentType)) null else PaneVideo(
                    Kind.TITLE, it.contentId, it.name, it.poster, line = episodeLine(it.season, it.episode, it.episodeTitle), type = it.contentType,
                    videoId = it.videoId, season = it.season, episode = it.episode, episodeName = it.episodeTitle, backdrop = it.backdrop, logo = it.logo,
                )
            }
        }

        fun of(title: QueuedTitle): PaneVideo = PaneVideo(
            Kind.TITLE, title.id, title.name, title.poster, line = episodeLine(title.season, title.episode, title.episodeName), type = title.type,
            videoId = title.videoId, season = title.season, episode = title.episode, episodeName = title.episodeName,
            backdrop = title.backdrop, logo = title.logo,
        )

        /** A Continue Watching entry: the film, or the episode it is at. */
        fun of(progress: WatchProgress): PaneVideo? = if (!canPlay(progress.contentId, progress.contentType)) null else PaneVideo(
            Kind.TITLE, progress.contentId, progress.name, progress.poster ?: progress.backdrop,
            line = episodeLine(progress.season, progress.episode, progress.episodeTitle), type = progress.contentType,
            videoId = progress.videoId.takeIf { progress.episode != null }, season = progress.season, episode = progress.episode,
            episodeName = progress.episodeTitle, backdrop = progress.backdrop, logo = progress.logo,
        )

        fun of(recording: LiveTvRecording): PaneVideo = PaneVideo(
            Kind.RECORDING, recording.id, recording.title, recording.channelLogo,
            line = listOfNotNull(recording.channelName.takeIf { it.isNotBlank() }, recording.episode?.takeIf { it.isNotBlank() }).joinToString(" · "),
        )

        fun nuTube(videoId: String, title: String, channel: String?, picture: String?, live: Boolean = false): PaneVideo =
            PaneVideo(Kind.NUTUBE, videoId, title, picture, line = channel, live = live)

        fun episodeLine(season: Int?, episode: Int?, name: String?): String? {
            if (season == null || episode == null) return null
            return listOfNotNull("S$season E$episode", name?.takeIf { it.isNotBlank() }).joinToString(" · ") // theme-check: ok (an episode number)
        }

        private fun canPlay(id: String, type: String): Boolean =
            id.isNotBlank() && WatchQueue.plays(type) && !com.nuvio.tv.livetv.home.SavedHomeIds.isSaved(id)
    }
}

/** Whether [this] stands for a film, a show, a nuTube video or a recording rather than a channel. */
internal val LiveChannel.isPaneVideo: Boolean get() = sourceId == PaneVideo.SOURCE_ID

/** The provider's own copy behind a title from On Demand, or null for any other title. */
internal val PaneVideo.providerUid: String? get() = if (kind == PaneVideo.Kind.TITLE) VodHomeIds.uidOf(id) else null

/**
 * The videos picked for Multiview, and where each one got to. Held in memory and per profile: a pane is closed when the
 * app goes to the background, and its video goes on from here when it opens again.
 */
internal object PaneVideos {
    private val known = MutableStateFlow<Map<Int, Map<String, PaneVideo>>>(emptyMap())
    val all: StateFlow<Map<Int, Map<String, PaneVideo>>> = known.asStateFlow()

    private val places = HashMap<String, Long>()
    private val finished = HashSet<String>()
    private val paused = HashSet<String>()
    private val counted = HashSet<String>()
    private val episodes = mutableStateMapOf<String, PaneVideo>()

    /** Multiview opened anew: what was watched elsewhere since counts, not where a pane stood last time. */
    @Synchronized
    fun newVisit() { places.clear(); finished.clear(); paused.clear(); counted.clear(); episodes.clear() }

    /** True once per playing of [key]: watched to the end is told to trackers a single time. */
    @Synchronized
    fun countWatched(profileId: Int, key: String): Boolean = counted.add("$profileId|$key")

    /** The episode a show's pane plays; null until it is known, and for anything but a show. */
    fun episode(profileId: Int, key: String): PaneVideo? = episodes["$profileId|$key"]

    fun setEpisode(profileId: Int, key: String, episode: PaneVideo) { episodes["$profileId|$key"] = episode }

    @Synchronized
    fun isPaused(profileId: Int, key: String): Boolean = "$profileId|$key" in paused

    @Synchronized
    fun setPaused(profileId: Int, key: String, on: Boolean) { if (on) paused += "$profileId|$key" else paused -= "$profileId|$key" }

    fun remember(profileId: Int, video: PaneVideo): LiveChannel {
        known.update { it + (profileId to it[profileId].orEmpty() + (video.key to video)) }
        return video.asChannel()
    }

    fun find(profileId: Int, key: String): PaneVideo? = known.value[profileId]?.get(key)

    @Synchronized
    fun place(profileId: Int, key: String): Long? = places["$profileId|$key"]

    @Synchronized
    fun keepPlace(profileId: Int, key: String, positionMs: Long) { places["$profileId|$key"] = positionMs }

    /** [key] played to its end: it doesn't begin again by itself. */
    @Synchronized
    fun finish(profileId: Int, key: String) { finished += "$profileId|$key"; places.remove("$profileId|$key") }

    @Synchronized
    fun isFinished(profileId: Int, key: String): Boolean = "$profileId|$key" in finished

    /** Picked again: it plays, and after its end it starts over, a show with its next episode. */
    @Synchronized
    fun playAgain(profileId: Int, key: String) {
        paused -= "$profileId|$key"
        counted -= "$profileId|$key"
        if (finished.remove("$profileId|$key")) { places.remove("$profileId|$key"); episodes.remove("$profileId|$key") }
    }
}

/** An episode of a show, as far as picking the next one needs it. */
internal class PaneEpisode(val season: Int, val episode: Int, val id: String, val name: String?)

/**
 * The episode of a show a pane plays: the one being watched, else the one after the last that was finished, else the first.
 * [episodes] in order; [progress] and [watched] by season and number.
 */
internal fun nextPaneEpisode(
    episodes: List<PaneEpisode>,
    progress: Map<Pair<Int, Int>, WatchProgress>,
    watched: Set<Pair<Int, Int>>,
): PaneEpisode? {
    val regular = episodes.filter { it.season > 0 }.ifEmpty { episodes }
    fun PaneEpisode.at() = season to episode
    val last = regular.filter { it.at() in progress }.maxByOrNull { progress.getValue(it.at()).lastWatched }
    if (last != null && !progress.getValue(last.at()).isCompleted()) return last
    val done = regular.indexOfLast { it.at() in watched || progress[it.at()]?.isCompleted() == true }
    val from = last?.let(regular::indexOf) ?: done
    return regular.drop(from + 1).firstOrNull { it.at() !in watched && progress[it.at()]?.isCompleted() != true }
        ?: regular.firstOrNull { it.at() !in watched && progress[it.at()]?.isCompleted() != true }
        ?: regular.firstOrNull()
}
