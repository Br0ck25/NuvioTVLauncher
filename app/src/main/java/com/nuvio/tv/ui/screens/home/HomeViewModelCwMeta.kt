package com.nuvio.tv.ui.screens.home

import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.WatchProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val CW_META_NEGATIVE_CACHE_TTL_MS = 5 * 60_000L

internal suspend fun HomeViewModel.resolveCwMeta(progress: WatchProgress) =
    resolveMetaForProgress(progress, cwMetaCache)

internal suspend fun HomeViewModel.resolveMetaForProgress(
    progress: WatchProgress,
    metaCache: MutableMap<String, CwMetaSummary?>
): CwMetaSummary? {
    val cacheKey = "${progress.contentType}:${progress.contentId}"
    synchronized(metaCache) {
        if (metaCache.containsKey(cacheKey)) {
            val cached = metaCache[cacheKey]
            if (cached != null) {
                return cached
            }
            val negativeCachedAt = cwMetaNegativeCacheTimestamps[cacheKey]
            if (negativeCachedAt != null &&
                SystemClock.elapsedRealtime() - negativeCachedAt < CW_META_NEGATIVE_CACHE_TTL_MS
            ) {
                return null
            }
            metaCache.remove(cacheKey)
            cwMetaNegativeCacheTimestamps.remove(cacheKey)
        }
    }

    val idCandidates = buildList {
        add(progress.contentId)
        if (progress.contentId.startsWith("tmdb:")) add(progress.contentId.substringAfter(':'))
    }.distinct()

    val typeCandidates = listOf(progress.contentType, "series", "tv").distinct()
    val useAllAddons = externalMetaPrefetchEnabled
    val resolved = run {
        var summary: CwMetaSummary? = null
        var attempts = 0
        for (type in typeCandidates) {
            for (candidateId in idCandidates) {
                attempts += 1
                val result = withTimeoutOrNull(6_000L) {
                    if (useAllAddons) {
                        metaRepository.getMetaFromAllAddons(
                            type = type,
                            id = candidateId
                        ).first { it !is NetworkResult.Loading }
                    } else {
                        metaRepository.getMetaFromPrimaryAddon(
                            type = type,
                            id = candidateId
                        ).first { it !is NetworkResult.Loading }
                    }
                }
                if (result == null) {
                    continue
                }
                when (result) {
                    is NetworkResult.Success<*> -> {
                    }
                    is NetworkResult.Error -> {
                    }
                    NetworkResult.Loading -> Unit
                }
                summary = ((result as? NetworkResult.Success<*>)?.data as? Meta)?.toCwSummary()
                if (summary != null) break
            }
            if (summary != null) break
        }
        // Fallback: if primary addon failed, try all addons before giving up.
        if (summary == null && !useAllAddons) {
            for (type in typeCandidates) {
                for (candidateId in idCandidates) {
                    attempts += 1
                    val fallbackResult = withTimeoutOrNull(6_000L) {
                        metaRepository.getMetaFromAllAddons(
                            type = type,
                            id = candidateId
                        ).first { it !is NetworkResult.Loading }
                    }
                    summary = ((fallbackResult as? NetworkResult.Success<*>)?.data as? Meta)?.toCwSummary()
                    if (summary != null) break
                }
                if (summary != null) break
            }
        }
        summary
    }

    synchronized(metaCache) {
        metaCache[cacheKey] = resolved
        if (resolved == null) {
            cwMetaNegativeCacheTimestamps[cacheKey] = SystemClock.elapsedRealtime()
        } else {
            cwMetaNegativeCacheTimestamps.remove(cacheKey)
        }
    }
    shuffleHomeRefresh.update { it.copy(metadata = it.metadata + 1) }
    return resolved
}

/**
 * Resolves badge episodes for a group of sibling IDs (same show).
 * Resolves only the primary ID, then cross-caches under all siblings.
 */
internal suspend fun HomeViewModel.resolveBadgeGroup(group: List<String>) {
    for (id in group) {
        val alreadyCached = synchronized(cwBadgeEpisodeCache) {
            cwBadgeEpisodeCache.containsKey("series:$id") ||
                cwBadgeEpisodeCache.containsKey("tv:$id")
        }
        if (!alreadyCached) {
            resolveBadgeEpisodes(id, "series")
        }
    }
}

/**
 * Lightweight badge-only resolve: fetches meta and extracts only aired (season, episode) pairs.
 * Does NOT populate cwMetaCache — keeps memory minimal for badge evaluation of many series.
 */
private suspend fun HomeViewModel.resolveBadgeEpisodes(
    contentId: String,
    contentType: String
): Set<Pair<Int, Int>>? {
    val cacheKey = "$contentType:$contentId"
    synchronized(cwBadgeEpisodeCache) {
        if (cwBadgeEpisodeCache.containsKey(cacheKey)) return cwBadgeEpisodeCache[cacheKey]
    }
    val existingSummary = synchronized(cwMetaCache) {
        cwMetaCache[cacheKey] ?: cwMetaCache["series:$contentId"] ?: cwMetaCache["tv:$contentId"]
    }
    if (existingSummary != null) {
        val episodes = existingSummary.watchableEpisodes()
            .mapNotNull { v -> v.season?.let { s -> v.episode?.let { e -> s to e } } }
            .toSet()
        existingSummary.earliestRevalidationMs()?.let { ms ->
            cwBadgeNextSeasonMs[contentId] = ms
        }
        synchronized(cwBadgeEpisodeCache) { cwBadgeEpisodeCache[cacheKey] = episodes }
        return episodes
    }

    if (contentId.startsWith("trakt:")) {
        synchronized(cwBadgeEpisodeCache) { cwBadgeEpisodeCache[cacheKey] = null }
        return null
    }
    val idCandidates = buildList {
        add(contentId)
        if (contentId.startsWith("tmdb:")) add(contentId.substringAfter(':'))
    }.distinct()
    val typeCandidates = listOf(contentType, "series", "tv").distinct()
    val useAllAddons = externalMetaPrefetchEnabled

    for (type in typeCandidates) {
        for (candidateId in idCandidates) {
            val result = withTimeoutOrNull(2_500L) {
                if (useAllAddons) {
                    metaRepository.getMetaFromAllAddons(type = type, id = candidateId)
                        .first { it !is NetworkResult.Loading }
                } else {
                    metaRepository.getMetaFromPrimaryAddon(type = type, id = candidateId)
                        .first { it !is NetworkResult.Loading }
                }
            } ?: continue
            val meta = (result as? NetworkResult.Success<*>)?.data as? Meta ?: continue
            val summary = meta.toCwSummary()
            val episodes = summary.watchableEpisodes()
                .mapNotNull { v -> v.season?.let { s -> v.episode?.let { e -> s to e } } }
                .toSet()
            summary.earliestRevalidationMs()?.let { ms ->
                cwBadgeNextSeasonMs[contentId] = ms
            }
            synchronized(cwBadgeEpisodeCache) { cwBadgeEpisodeCache[cacheKey] = episodes }
            return episodes
        }
    }
    synchronized(cwBadgeEpisodeCache) { cwBadgeEpisodeCache[cacheKey] = null }
    return null
}

internal fun HomeViewModel.persistLocalContinueWatchingMetadata(
    originalItems: List<ContinueWatchingItem>,
    enrichedItems: List<ContinueWatchingItem>,
    pipelineProfileId: Int
) {
    val localItems = enrichedItems.indices.mapNotNull { index ->
        val original = originalItems.getOrNull(index) as? ContinueWatchingItem.InProgress ?: return@mapNotNull null
        val enriched = enrichedItems.getOrNull(index) as? ContinueWatchingItem.InProgress ?: return@mapNotNull null
        enriched.progress.takeIf { it != original.progress }
    }

    // Use the full UI state for cache snapshots so async-injected items are included.
    val currentUiItems = _uiState.value.continueWatchingItems + _uiState.value.upcomingItems

    // Build next-up snapshot for cache
    val brokenUrls = com.nuvio.tv.ui.components.brokenImageUrls
    viewModelScope.launch(Dispatchers.IO) {
        if (profileManager.activeProfileId.value != pipelineProfileId) return@launch
        val ratingVisibility = layoutPreferenceDataStore.detailImdbRatingsVisibility.first()
        val nextUpSnapshot = currentUiItems.mapNotNull { item ->
            val nextUp = item as? ContinueWatchingItem.NextUp ?: return@mapNotNull null
            val info = nextUp.info
            com.nuvio.tv.data.local.CachedNextUpItem(
                contentId = info.contentId,
                contentType = info.contentType,
                name = info.name,
                poster = info.poster,
                backdrop = info.backdrop,
                logo = info.logo,
                videoId = info.videoId,
                season = info.season,
                episode = info.episode,
                episodeTitle = info.episodeTitle,
                episodeDescription = info.episodeDescription,
                thumbnail = info.thumbnail?.takeIf { it !in brokenUrls },
                released = info.released,
                hasAired = info.hasAired,
                airDateLabel = info.airDateLabel,
                lastWatched = info.lastWatched,
                imdbRating = info.imdbRating,
                genres = info.genres,
                releaseInfo = info.releaseInfo,
                sortTimestamp = info.sortTimestamp,
                releaseTimestamp = info.releaseTimestamp,
                isReleaseAlert = info.isReleaseAlert,
                isNewSeasonRelease = info.isNewSeasonRelease,
                seedSeason = info.seedSeason,
                seedEpisode = info.seedEpisode,
                contentLanguage = info.contentLanguage,
                ratingVisible = ratingVisibility.showEpisodeRating(isWatched = false),
                remainingEpisodes = info.remainingEpisodes
            )
        }

        // Build in-progress snapshot for cache
        val inProgressSnapshot = currentUiItems.mapNotNull { item ->
            val ip = item as? ContinueWatchingItem.InProgress ?: return@mapNotNull null
            val p = ip.progress
            val isSeries = p.contentType.let { it == "series" || it == "anime" || it == "tv" }
            com.nuvio.tv.data.local.CachedInProgressItem(
                contentId = p.contentId,
                contentType = p.contentType,
                name = p.name,
                poster = p.poster,
                backdrop = p.backdrop,
                logo = p.logo,
                videoId = p.videoId,
                season = p.season,
                episode = p.episode,
                episodeTitle = p.episodeTitle,
                position = p.position,
                duration = p.duration,
                lastWatched = p.lastWatched,
                progressPercent = p.progressPercent,
                episodeThumbnail = ip.episodeThumbnail?.takeIf { it !in brokenUrls },
                episodeDescription = ip.episodeDescription,
                episodeImdbRating = ip.episodeImdbRating,
                genres = ip.genres,
                releaseInfo = ip.releaseInfo,
                contentLanguage = ip.contentLanguage,
                ratingVisible = !isSeries || ratingVisibility.showEpisodeRating(isWatched = p.isCompleted()),
                remainingEpisodes = ip.remainingEpisodes
            )
        }

        if (nextUpSnapshot.isNotEmpty()) {
            runCatching { cwEnrichmentCache.saveNextUpSnapshot(nextUpSnapshot, force = true) }
        }
        if (inProgressSnapshot.isNotEmpty()) {
            runCatching { cwEnrichmentCache.saveInProgressSnapshot(inProgressSnapshot, force = true) }
        }
        val persistable = localItems.filter { it.hasRenderableMetadata() }
        if (persistable.isEmpty()) return@launch
        // Only persist metadata for entries still visible in CW. Between the start
        // of this pipeline cycle and now the user may have removed items — writing
        // them back would resurrect them on next launch.
        val visibleContentIds = (_uiState.value.continueWatchingItems + _uiState.value.upcomingItems).mapNotNullTo(mutableSetOf()) { item ->
            when (item) {
                is ContinueWatchingItem.InProgress -> item.progress.contentId
                is ContinueWatchingItem.NextUp -> item.info.contentId
            }
        }
        val stillVisible = persistable.filter { it.contentId in visibleContentIds }
        if (stillVisible.isEmpty()) return@launch
        runCatching {
            watchProgressRepository.saveProgressBatch(stillVisible, syncRemote = false)
        }
    }
}

private fun WatchProgress.hasRenderableMetadata(): Boolean {
    return name.isNotBlank() || poster != null || backdrop != null || logo != null || episodeTitle != null
}

internal fun HomeViewModel.publishBadgeUpdate(
    allWatchedEpisodes: Map<String, Set<Pair<Int, Int>>>
) {
    val validatedNotFullyWatched = mutableSetOf<String>()
    val updatedFullyWatched = allWatchedEpisodes.keys
        .filter { contentId ->
            val cacheKey = "series:$contentId"
            val airedEpisodes = synchronized(cwBadgeEpisodeCache) {
                cwBadgeEpisodeCache[cacheKey] ?: cwBadgeEpisodeCache["tv:$contentId"]
            } ?: return@filter false
            if (airedEpisodes.isEmpty()) return@filter false
            val watched = allWatchedEpisodes[contentId] ?: return@filter false
            val allWatched = isFullyWatchedAgainstAiredList(airedEpisodes, watched)
            val fullyWatchedByCount = !allWatched &&
                watched.size >= airedEpisodes.size
            if (!allWatched && !fullyWatchedByCount && watched.isNotEmpty()) {
                validatedNotFullyWatched.add(contentId)
            }
            allWatched || fullyWatchedByCount
        }
        .toSet()
    // Expand IDs: for each fully-watched IMDB ID, also include the
    // "tmdb:<id>" variant so catalogs that use TMDB IDs get the badge too.
    // Additionally expand with anime-tracker siblings (mal:, kitsu:, anidb:, anilist:)
    // so catalogs using those IDs also show the badge.
    val siblingMap = cwLastShowIdSiblings
    val expandedFullyWatched = buildSet {
        addAll(updatedFullyWatched)
        for (contentId in updatedFullyWatched) {
            if (contentId.startsWith("tt")) {
                tmdbService.cachedTmdbId(contentId)?.let { tmdbId ->
                    add("tmdb:$tmdbId")
                }
            }
            siblingMap[contentId]?.forEach { siblingId ->
                if (siblingId != contentId && !siblingId.startsWith("__")) {
                    add(siblingId)
                }
            }
        }
    }
    val expandedNotFullyWatched = buildSet {
        addAll(validatedNotFullyWatched)
        for (contentId in validatedNotFullyWatched) {
            if (contentId.startsWith("tt")) {
                tmdbService.cachedTmdbId(contentId)?.let { tmdbId ->
                    add("tmdb:$tmdbId")
                }
            }
            siblingMap[contentId]?.forEach { siblingId ->
                if (siblingId != contentId && !siblingId.startsWith("__")) {
                    add(siblingId)
                }
            }
        }
    }
    val current = fullyWatchedSeriesIds.fullyWatchedSeriesIds.value
    val merged = (current - expandedNotFullyWatched) + expandedFullyWatched
    val allValidatedIds = expandedFullyWatched + expandedNotFullyWatched
    val revalidateAt = buildMap {
        for (contentId in expandedFullyWatched) {
            // Prefer next unaired episode air time (mid-season) over default 7-day TTL.
            cwBadgeNextSeasonMs[contentId]?.let { put(contentId, it) }
        }
        for (contentId in expandedNotFullyWatched) {
            put(contentId, Long.MAX_VALUE)
        }
    }
    fullyWatchedSeriesIds.updateWithValidation(merged, allValidatedIds, revalidateAt)
}
