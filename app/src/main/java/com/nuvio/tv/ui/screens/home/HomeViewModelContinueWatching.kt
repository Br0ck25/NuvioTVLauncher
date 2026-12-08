package com.nuvio.tv.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.player.PlayerSessionTracker
import com.nuvio.tv.core.util.isEpisodeReleaseAired
import com.nuvio.tv.core.util.parseEpisodeReleaseInstant
import com.nuvio.tv.domain.model.ContinueWatchingSortMode
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.ui.util.parseEpisodeReleaseDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal const val CW_MAX_RECENT_PROGRESS_ITEMS = 300
internal const val CW_MAX_NEXT_UP_LOOKUPS = 32
internal const val CW_MAX_NEXT_UP_CONCURRENCY = 4
internal const val CW_MAX_ENRICHMENT_CONCURRENCY = 4
internal const val CW_PROGRESS_DEBOUNCE_MS = 500L

internal data class ProgressSnapshot(
    val items: List<WatchProgress>,
    val nextUpSeeds: List<WatchProgress>,
    val hasLoadedRemoteProgress: Boolean
)

internal data class ContinueWatchingSettingsSnapshot(
    val items: List<WatchProgress>,
    val nextUpSeeds: List<WatchProgress>,
    val daysCap: Int,
    val dismissedNextUp: Set<String>,
    val showUnairedNextUp: Boolean,
    val nextUpFromFurthestEpisode: Boolean,
    val continueWatchingSortMode: ContinueWatchingSortMode,
    val watchedItemsVersion: Int,  // triggers re-evaluation when watched items change
    val hasLoadedRemoteProgress: Boolean,
    /** On Demand titles have their own Home row, so leave them out here. */
    val onDemandHomeRowActive: Boolean = false
)

/**
 * Lightweight projection of [Meta] for CW pipeline caching.
 * Drops cast, crew, trailers, streams, release dates, and other heavy fields
 * that are never read by continue-watching or badge evaluation.
 */
internal data class CwMetaSummary(
    val id: String,
    val name: String,
    val poster: String?,
    val backdropUrl: String?,
    val logo: String?,
    val description: String?,
    val genres: List<String>,
    val releaseInfo: String?,
    val imdbRating: Float?,
    val language: String?,
    val country: String?,
    val videos: List<CwVideoSummary>
) {
    fun watchableEpisodes(): List<CwVideoSummary> {
        val candidates = videos.filter { it.season != null && it.episode != null && it.season > 0 }
        fun isFutureRelease(raw: String?): Boolean = isEpisodeReleaseAired(raw) == false
        val unavailableSeasons = candidates.groupBy { it.season }
            .filter { (_, eps) ->
                val first = eps.minByOrNull { it.episode ?: Int.MAX_VALUE } ?: return@filter false
                if (first.available == false) return@filter true
                isFutureRelease(first.released)
            }.keys
        return candidates
            .filter { it.season !in unavailableSeasons }
            .filter { it.available != false && !isFutureRelease(it.released) }
    }

    /**
     * Regular episodes after the latest episode the user has watched, or null when the addon
     * has no episode list. Earlier unwatched episodes are ignored: someone who jumped to a
     * later episode should see what is left from that point, not the whole back catalogue.
     * Only episodes that have actually aired are counted; future episodes are not "left".
     */
    fun remainingEpisodeCount(watched: Set<Pair<Int, Int>>): Int? {
        val episodes = watchableEpisodes().mapNotNull { video ->
            val season = video.season
            val episode = video.episode
            if (season != null && season > 0 && episode != null) season to episode else null
        }.distinct()
        return remainingEpisodeCountFrom(episodes, watched)
    }

    /**
     * Returns the start-of-day (00:00 UTC) epochMs of the earliest upcoming season's
     * first episode release date minus 7 days, or null if no upcoming seasons are known.
     * Subtracts 7 days so revalidation triggers a week before the premiere,
     * allowing the countdown badge ("Airs in X days") to appear in CW.
     * Uses start-of-day so revalidation triggers right after midnight, not at
     * the exact broadcast time.
     */
    fun earliestUpcomingSeasonMs(): Long? {
        val today = java.time.LocalDate.now()
        val sevenDaysMs = 7L * 24 * 60 * 60 * 1000
        val candidates = videos.filter { (it.season ?: 0) > 0 }
        return candidates.groupBy { it.season }
            .mapNotNull { (_, eps) ->
                val first = eps.minByOrNull { it.episode ?: Int.MAX_VALUE } ?: return@mapNotNull null
                if (first.available == false) return@mapNotNull null
                val date = parseEpisodeReleaseDate(first.released)
                if (date == null) return@mapNotNull null
                if (date.isAfter(today)) {
                    val premiereMs = date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    // Trigger revalidation 7 days before premiere so countdown badge shows up
                    (premiereMs - sevenDaysMs).coerceAtLeast(System.currentTimeMillis())
                } else null
            }
            .minOrNull()
    }

    /**
     * Earliest not-yet-aired episode release instant (mid-season or new season).
     * Used as a revalidation deadline so currently-airing "caught up" series are
     * re-checked the day a new episode drops, instead of waiting the default 7-day TTL.
     */
    fun earliestUpcomingEpisodeMs(now: Instant = Instant.now()): Long? {
        return videos
            .asSequence()
            .filter { (it.season ?: 0) > 0 && it.available != false }
            .mapNotNull { video -> parseEpisodeReleaseInstant(video.released) }
            .filter { it.isAfter(now) }
            .minOrNull()
            ?.toEpochMilli()
    }

    /** Best revalidation deadline: next episode air time, else next-season window. */
    fun earliestRevalidationMs(now: Instant = Instant.now()): Long? =
        listOfNotNull(earliestUpcomingEpisodeMs(now), earliestUpcomingSeasonMs()).minOrNull()
}

internal data class CwVideoSummary(
    val id: String,
    val title: String?,
    val released: String?,
    val thumbnail: String?,
    val season: Int?,
    val episode: Int?,
    val overview: String?,
    val available: Boolean? = null,
    val rating: Double? = null
)

internal fun Meta.toCwSummary(): CwMetaSummary = CwMetaSummary(
    id = id,
    name = name,
    poster = poster,
    backdropUrl = backdropUrl,
    logo = logo,
    description = description,
    genres = genres,
    releaseInfo = releaseInfo,
    imdbRating = imdbRating,
    language = language,
    country = country,
    videos = videos.map { v ->
        CwVideoSummary(
            id = v.id,
            title = v.title,
            released = v.released,
            thumbnail = v.thumbnail,
            season = v.season,
            episode = v.episode,
            overview = v.overview,
            available = v.available,
            rating = v.rating
        )
    }
)

/**
 * Holds pipeline runs while the in-app player is open. Home is covered then, and a rebuild (for
 * example when the episode crosses the watched threshold) allocates enough to stall playback
 * on low-memory TV devices. The hold also covers pause, buffering and seeks, so a held rebuild
 * cannot start mid-episode and keep running once playback resumes. The latest snapshot runs
 * once the player closes.
 */
internal fun Flow<ContinueWatchingSettingsSnapshot>.holdWhilePlayerOpen(): Flow<ContinueWatchingSettingsSnapshot> =
    combine(this, PlayerSessionTracker.isSessionOpen) { snapshot, playerOpen ->
        snapshot.takeUnless { playerOpen }
    }
        .filterNotNull()
        .distinctUntilChanged { old, new -> old === new }

private val upcomingReleaseComparator = compareBy<ContinueWatchingItem, LocalDate?>(nullsLast()) { item ->
    parseEpisodeReleaseDate((item as? ContinueWatchingItem.NextUp)?.info?.released)
}.thenBy(nullsLast()) { item ->
    parseTimedEpisodeReleaseInstant((item as? ContinueWatchingItem.NextUp)?.info?.released)
}

private fun parseTimedEpisodeReleaseInstant(raw: String?): Instant? {
    val value = raw?.trim() ?: return null
    if (runCatching { DateTimeFormatter.ISO_DATE_TIME.parse(value) }.isFailure) {
        return runCatching { Instant.parse(value) }.getOrNull()
    }
    return parseEpisodeReleaseInstant(value)
}

internal fun sortContinueWatchingItems(
    items: List<ContinueWatchingItem>,
    mode: ContinueWatchingSortMode
): List<ContinueWatchingItem> {
    return when (mode) {
        ContinueWatchingSortMode.DEFAULT, ContinueWatchingSortMode.SPLIT_UPCOMING -> items.sortedByDescending { item ->
            when (item) {
                is ContinueWatchingItem.InProgress -> item.progress.lastWatched
                is ContinueWatchingItem.NextUp -> item.info.sortTimestamp
            }
        }

        ContinueWatchingSortMode.STREAMING_STYLE -> {
            val (released, unreleased) = items.partition { item ->
                when (item) {
                    is ContinueWatchingItem.InProgress -> true // in-progress is always released
                    is ContinueWatchingItem.NextUp -> item.info.hasAired
                }
            }

            val sortedReleased = released.sortedByDescending { item ->
                when (item) {
                    is ContinueWatchingItem.InProgress -> item.progress.lastWatched
                    is ContinueWatchingItem.NextUp -> if (item.info.isReleaseAlert) item.info.sortTimestamp else item.info.lastWatched
                }
            }

            val sortedUnreleased = unreleased.sortedWith(upcomingReleaseComparator)

            sortedReleased + sortedUnreleased
        }
    }
}

internal fun mergeContinueWatchingItems(
    inProgressItems: List<ContinueWatchingItem.InProgress>,
    nextUpItems: List<ContinueWatchingItem.NextUp>,
    mode: ContinueWatchingSortMode = ContinueWatchingSortMode.DEFAULT
): List<ContinueWatchingItem> {
    val allInProgressIds = inProgressItems
        .asSequence()
        .map { it.progress }
        .filter { isSeriesTypeCW(it.contentType) }
        .map { it.contentId }
        .filter { it.isNotBlank() }
        .toSet()

    val filteredNextUpItems = nextUpItems.filter { item ->
        item.info.contentId !in allInProgressIds
    }

    val combined = inProgressItems + filteredNextUpItems

    val seen = mutableSetOf<String>()
    val deduplicated = combined.filter { item ->
        val contentId = when (item) {
            is ContinueWatchingItem.InProgress -> item.progress.contentId
            is ContinueWatchingItem.NextUp -> item.info.contentId
        }
        contentId.isBlank() || seen.add(contentId)
    }

    return sortContinueWatchingItems(deduplicated, mode)
}

/**
 * Splits items into (mainRow, upcomingRow) for [ContinueWatchingSortMode.SPLIT_UPCOMING].
 * Upcoming items are unaired NextUp episodes; everything else stays in the main row.
 * For other modes, all items go into mainRow and upcomingRow is empty.
 */
internal fun splitUpcomingItems(
    items: List<ContinueWatchingItem>,
    mode: ContinueWatchingSortMode,
    upcomingRowShown: Boolean = true,
): Pair<List<ContinueWatchingItem>, List<ContinueWatchingItem>> {
    // With the Upcoming row off, nothing is split out: unaired episodes stay in Continue Watching.
    if (mode != ContinueWatchingSortMode.SPLIT_UPCOMING || !upcomingRowShown) {
        // The Calendar's cards (new episodes of shows whose bell is rung, and the
        // Upcoming row) go in here, where every update of Continue Watching passes.
        return com.nuvio.tv.livetv.calendar.CalendarHomeFeed.apply(items, emptyList())
    }
    val (upcoming, main) = items.partition { item ->
        item is ContinueWatchingItem.NextUp && !item.info.hasAired
    }
    val sortedUpcoming = upcoming.sortedWith(upcomingReleaseComparator)
    return com.nuvio.tv.livetv.calendar.CalendarHomeFeed.apply(main, sortedUpcoming)
}

internal fun buildLightweightEpisodeVideoId(
    contentId: String,
    season: Int,
    episode: Int
): String = "$contentId:$season:$episode"

internal fun NextUpInfo.toProgressSeed(): WatchProgress {
    return WatchProgress(
        contentId = contentId,
        contentType = contentType,
        name = name,
        poster = poster,
        backdrop = backdrop,
        logo = logo,
        videoId = videoId,
        season = seedSeason ?: season,
        episode = seedEpisode ?: episode,
        episodeTitle = episodeTitle,
        position = 1L,
        duration = 1L,
        lastWatched = lastWatched
    )
}

internal fun isSeriesTypeCW(type: String?): Boolean {
    return type.equals("series", ignoreCase = true) || type.equals("tv", ignoreCase = true)
}

internal fun extractImdbIdFromContentId(contentId: String): String? {
    val regex = Regex("tt\\d+")
    return regex.find(contentId)?.value
}

/**
 * Clears a stale "fully watched" checkmark after Continue Watching resolves an
 * aired next episode the user has not watched yet (typical mid-season drop day).
 *
 * Also injects that episode into the badge episode cache so a later
 * [publishBadgeUpdate] pass does not re-add the badge from a stale aired list.
 */
internal fun HomeViewModel.clearStaleFullyWatchedForAiredNextUp(
    contentId: String,
    nextSeason: Int?,
    nextEpisode: Int?
) {
    val toRemove = buildSet {
        add(contentId)
        if (contentId.startsWith("tt")) {
            tmdbService.cachedTmdbId(contentId)?.let { tmdbId ->
                add("tmdb:$tmdbId")
            }
        }
    }
    val current = fullyWatchedSeriesIds.fullyWatchedSeriesIds.value
    if (toRemove.any { it in current }) {
        fullyWatchedSeriesIds.updateWithValidation(
            ids = current - toRemove,
            validatedIds = toRemove,
            revalidateAt = toRemove.associateWith { Long.MAX_VALUE }
        )
    }
    synchronized(cwBadgeEpisodeCache) {
        listOf("series:$contentId", "tv:$contentId").forEach { key ->
            val existing = cwBadgeEpisodeCache[key] ?: return@forEach
            mergeAiredNextEpisodeIntoBadgeCache(existing, nextSeason, nextEpisode)?.let {
                cwBadgeEpisodeCache[key] = it
            }
        }
        // If only the tv: key was populated, mirror onto series: for publishBadgeUpdate.
        val seriesKey = "series:$contentId"
        if (!cwBadgeEpisodeCache.containsKey(seriesKey)) {
            val fromTv = cwBadgeEpisodeCache["tv:$contentId"]
            mergeAiredNextEpisodeIntoBadgeCache(fromTv, nextSeason, nextEpisode)?.let {
                cwBadgeEpisodeCache[seriesKey] = it
            }
        }
    }
}

internal fun String?.normalizeImageUrl(): String? = this
    ?.trim()
    ?.takeIf { it.isNotEmpty() }

internal fun HomeViewModel.removeContinueWatchingPipeline(
    contentId: String,
    season: Int? = null,
    episode: Int? = null,
    isNextUp: Boolean = false
) {
    // A YouTube video comes off its own row only; its history and saved place are left alone.
    if (com.nuvio.tv.youtube.YouTubeProgress.isYouTubeId(contentId)) {
        com.nuvio.tv.youtube.YouTubeProgress.hideFromContinueWatching(appContext, contentId)
        return
    }
    if (isNextUp) {
        val dismissKey = nextUpDismissKey(contentId)
        _uiState.update { state ->
            state.copy(
                continueWatchingItems = state.continueWatchingItems.filterNot { item ->
                    when (item) {
                        is ContinueWatchingItem.NextUp ->
                            nextUpDismissKey(item.info.contentId) == dismissKey
                        is ContinueWatchingItem.InProgress -> false
                    }
                },
                upcomingItems = state.upcomingItems.filterNot { item ->
                    when (item) {
                        is ContinueWatchingItem.NextUp ->
                            nextUpDismissKey(item.info.contentId) == dismissKey
                        is ContinueWatchingItem.InProgress -> false
                    }
                }
            )
        }
        viewModelScope.launch {
            traktSettingsDataStore.addDismissedNextUpKey(dismissKey)
        }
        return
    }
    viewModelScope.launch {
        // Optimistic UI: remove the item from the CW list immediately
        // so the user sees instant feedback while the DataStore write propagates.
        _uiState.update { state ->
            state.copy(
                continueWatchingItems = state.continueWatchingItems.filterNot { item ->
                    when (item) {
                        is ContinueWatchingItem.InProgress -> item.progress.contentId == contentId
                        is ContinueWatchingItem.NextUp -> item.info.contentId == contentId
                    }
                },
                upcomingItems = state.upcomingItems.filterNot { item ->
                    when (item) {
                        is ContinueWatchingItem.InProgress -> item.progress.contentId == contentId
                        is ContinueWatchingItem.NextUp -> item.info.contentId == contentId
                    }
                },
                onDemandContinueWatchingItems = state.onDemandContinueWatchingItems.filterNot { item ->
                    when (item) {
                        is ContinueWatchingItem.InProgress -> item.progress.contentId == contentId
                        is ContinueWatchingItem.NextUp -> item.info.contentId == contentId
                    }
                }
            )
        }
        val targetSeason = if (isNextUp) season else null
        val targetEpisode = if (isNextUp) episode else null
        watchProgressRepository.removeProgress(
            contentId = contentId,
            season = targetSeason,
            episode = targetEpisode
        )
    }
}

/**
 * Keeps what a card showed for its series when the card moves on to another episode.
 *
 * The title, artwork, genres and title ratings belong to the series, so they stay from the card
 * enriched earlier until the new episode is enriched. Without this the card showed the raw progress
 * title (e.g. the Simkl one) between the two. Episode fields are left to the new episode.
 */
internal fun NextUpInfo.withSeriesFieldsFrom(source: NextUpInfo): NextUpInfo = copy(
    name = source.name.takeIf { it.isNotBlank() } ?: name,
    poster = source.poster ?: poster,
    backdrop = source.backdrop ?: backdrop,
    logo = source.logo ?: logo,
    genres = source.genres.ifEmpty { genres },
    releaseInfo = source.releaseInfo ?: releaseInfo,
    contentLanguage = source.contentLanguage ?: contentLanguage,
    mdbListRatings = source.mdbListRatings ?: mdbListRatings,
    // Without this the "N EP left" badge vanished whenever the card changed episode.
    remainingEpisodes = source.remainingEpisodes ?: remainingEpisodes
)

/** [withSeriesFieldsFrom] for a card that was in progress, e.g. an episode marked watched mid-way. */
internal fun NextUpInfo.withSeriesFieldsFrom(source: ContinueWatchingItem.InProgress): NextUpInfo = copy(
    name = source.progress.name.takeIf { it.isNotBlank() } ?: name,
    poster = source.progress.poster ?: poster,
    backdrop = source.progress.backdrop ?: backdrop,
    logo = source.progress.logo ?: logo,
    genres = source.genres.ifEmpty { genres },
    releaseInfo = source.releaseInfo ?: releaseInfo,
    contentLanguage = source.contentLanguage ?: contentLanguage,
    mdbListRatings = source.mdbListRatings ?: mdbListRatings,
    // Same reason as the overload above: the badge must survive the move to Next Up.
    remainingEpisodes = source.remainingEpisodes ?: remainingEpisodes
)
