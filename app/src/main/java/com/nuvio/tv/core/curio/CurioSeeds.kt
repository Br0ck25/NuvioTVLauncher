package com.nuvio.tv.core.curio

import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.WatchProgress

/**
 * Turns watch history into the taste anchors Curio ranks against.
 *
 * Two rules matter here:
 *
 * **A series is one seed, not one per episode.** Watching ten episodes of a show must not crowd
 * the other seven seeds out of the eight available; the show is the taste, the episode is not.
 *
 * **How it was watched decides how much it counts.** A finished series say much more about taste
 * than one that was abandoned after ten minutes, so the weight comes from completion and from the
 * profile's own reaction.
 */
internal object CurioSeeds {

    /**
     * Builds seeds from [history], newest first.
     *
     * Genres are left empty on purpose: they live in the catalog, not the history, so the caller
     * fills them in from the metadata it already loaded. A seed without them simply contributes
     * no affinity and no taste of its own.
     */
    fun build(
        history: List<WatchProgress>,
        reactions: CurioReactions = CurioReactions(),
        dismissed: Set<String> = emptySet(),
        limit: Int = CURIO_SEED_LIMIT,
    ): List<CurioSeed> =
        history
            .asSequence()
            .filter { it.contentId.isNotBlank() && it.name.isNotBlank() }
            .filterNot { it.curioSeedKey() in dismissed }
            .groupBy { it.curioSeedKey() }
            .mapNotNull { (key, entries) -> seedFor(key, entries, reactions) }
            // The most recent taste leads, and the eight seeds come from the eight latest shows.
            // Deduplicated on kind and id: a film and a series can share an addon id, and they are
            // different tastes, so keying on the id alone would silently drop one of them.
            .sortedByDescending { it.lastWatched }
            .distinctBy { CurioDeckBuilder.keyFor(it.kind, it.id) }
            .take(limit)
            .mapIndexed { index, entry ->
                CurioSeed(
                    id = entry.id,
                    name = entry.name,
                    kind = entry.kind,
                    genres = emptySet(),
                    weight = entry.weight,
                    recency = index,
                )
            }

    /**
     * A series is seeded once, from its most recent episode, and judged by the whole show rather
     * than by that one episode.
     */
    private fun seedFor(
        key: String,
        entries: List<WatchProgress>,
        reactions: CurioReactions,
    ): SeedEntry? {
        val newest = entries.maxByOrNull { it.lastWatched } ?: return null
        val isSeries = entries.any { it.season != null && it.episode != null } ||
            newest.contentType.equals("series", ignoreCase = true)
        val completion = if (isSeries) {
            // A show counts as finished when its latest episode was finished; that is the only
            // signal the history carries, and it is the same rule Continue Watching uses.
            if (newest.isCompleted()) SERIES_FINISHED else seriesProgressWeight(entries)
        } else {
            when {
                newest.isCompleted() -> MOVIE_FINISHED
                else -> progressWeight(newest.progressPercentage)
            }
        }
        val reactionWeight = when (key) {
            in reactions.loved -> LOVE_WEIGHT
            in reactions.liked -> LIKE_WEIGHT
            else -> 1.0
        }
        return SeedEntry(
            id = newest.contentId,
            name = newest.name,
            kind = if (isSeries) CurioKind.Series else CurioKind.Movie,
            weight = completion * reactionWeight,
            lastWatched = newest.lastWatched,
        )
    }

    /**
     * How far through a show the profile is, from how many of its episodes were started.
     *
     * This is deliberately gentle: without an episode count there is no way to know how much of
     * the show is left, so a show with several episodes started counts as clearly enjoyed but is
     * not called finished.
     */
    private fun seriesProgressWeight(entries: List<WatchProgress>): Double {
        val started = entries.count { it.position > 0L || it.progressPercentage > 0f }
        val finished = entries.count { it.isCompleted() }
        return when {
            finished >= SERIES_FINISHED_EPISODES -> SERIES_WELL_WATCHED
            started >= 2 -> SERIES_STARTED
            else -> progressWeight(entries.maxOfOrNull { it.progressPercentage } ?: 0f)
        }
    }

    private fun progressWeight(fraction: Float): Double = when {
        fraction >= 0.5f -> 1.0
        fraction >= 0.1f -> 0.7
        fraction > 0f -> 0.5
        else -> 1.0
    }

    /** A film and a series are different seeds even when an addon gave them the same id. */
    private fun WatchProgress.curioSeedKey(): String {
        val kind = if (season != null || contentType.equals("series", ignoreCase = true)) "series" else "movie"
        return "$kind:${contentId.trim().lowercase()}"
    }

    private data class SeedEntry(
        val id: String,
        val name: String,
        val kind: CurioKind,
        val weight: Double,
        val lastWatched: Long,
    )
}

/** The kind a title belongs on. An anime is a series as far as the shelf is concerned. */
internal fun curioKindOf(type: ContentType): CurioKind? = when (type) {
    ContentType.MOVIE -> CurioKind.Movie
    ContentType.SERIES, ContentType.TV -> CurioKind.Series
    else -> null
}

private const val MOVIE_FINISHED = 1.3
private const val SERIES_FINISHED = 1.25
private const val SERIES_WELL_WATCHED = 1.1
private const val SERIES_STARTED = 0.9
private const val SERIES_FINISHED_EPISODES = 3
private const val LOVE_WEIGHT = 1.5
private const val LIKE_WEIGHT = 1.2
