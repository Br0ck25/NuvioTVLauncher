package com.nuvio.tv.core.curio

import com.nuvio.tv.domain.model.MetaPreview
import kotlin.math.ln1p

/**
 * Curio: what to watch tonight, worked out from what this profile has already watched.
 *
 * Everything here is local and deterministic. No account, no key, no service: the picks are a
 * function of the catalogs already loaded and the history already on the box, so the same inputs
 * always produce the same shelf.
 *
 * The idea that separates this from a plain "more like this" list is the clustering: watched
 * titles are grouped into the tastes they belong to, and each taste gets its own row. A profile
 * that watches slow science fiction and comfort sitcoms sees both, named, instead of one blended
 * row that suits neither.
 */

/** Which half of the shelf a title belongs to. */
enum class CurioKind(val key: String) {
    Movie("movie"),
    Series("series"),
}

/** The quick answer to "what do I feel like", which reorders the shelf. */
enum class CurioMood(val storageKey: String) {
    ForYou("for_you"),
    Lighter("lighter"),
    Darker("darker"),
    Newer("newer"),
    Older("older"),
    HiddenGems("hidden_gems"),
    Family("family"),
    International("international"),
    Quick("quick");

    companion object {
        fun fromStorageKey(value: String?): CurioMood =
            entries.firstOrNull { it.storageKey == value } ?: ForYou
    }
}

/** Why a title is on the shelf, so the row can say it in plain words. */
sealed interface CurioReason {
    /** The row itself is a taste, so no per-title reason is needed. */
    data class Taste(val cluster: String) : CurioReason
    data class Genre(val genre: String) : CurioReason
    data object HiddenGem : CurioReason
    data object NewRelease : CurioReason
    data object Popular : CurioReason
}

/** One watched title, weighted by how it was watched and how it was rated. */
data class CurioSeed(
    val id: String,
    val name: String,
    val kind: CurioKind,
    val genres: Set<String>,
    val weight: Double,
    /** Position in the history, 0 being the most recent. Recency decays the weight. */
    val recency: Int,
) {
    /** A recent, finished, loved title pulls much harder than an old one abandoned early. */
    val strength: Double get() = weight / (recency.coerceAtLeast(0) + 1.0)
}

/** Watched titles that belong together, with a name built from what they share. */
data class CurioTaste(
    val name: String,
    val seeds: List<CurioSeed>,
    val genres: Set<String>,
)

data class CurioCandidate(
    val item: MetaPreview,
    val kind: CurioKind,
    /** Names of the seeds this title was recommended from, where the addon said so. */
    val relatedTo: Set<String> = emptySet(),
)

data class CurioPick(
    val item: MetaPreview,
    val reason: CurioReason,
)

data class CurioRow(
    val taste: CurioTaste?,
    val kind: CurioKind?,
    val picks: List<CurioPick>,
)

/** The whole shelf: rows for films and rows for series, built once per Home refresh. */
data class CurioDeck(
    val movieRows: List<CurioRow> = emptyList(),
    val seriesRows: List<CurioRow> = emptyList(),
) {
    val isEmpty: Boolean get() = movieRows.isEmpty() && seriesRows.isEmpty()

    fun rowsFor(kind: CurioKind?): List<CurioRow> = when (kind) {
        CurioKind.Movie -> movieRows
        CurioKind.Series -> seriesRows
        null -> movieRows + seriesRows
    }
}

// ------------------------------------------------------------------------------ clustering

/**
 * Groups seeds into the tastes they belong to.
 *
 * Two titles join the same taste when one's genres are largely contained in the other's
 * ([curioAffinity]), not when they merely share one. Genres are broad and addons stack them, so
 * "science fiction, drama, adventure" and "science fiction, thriller" belong together (half of
 * the smaller set matches), while two films that only both say "drama" do not — otherwise almost
 * everything collapses into one taste and the separate rows, which are the point, never appear.
 *
 * Clusters grow from the strongest seed outwards, so a strongly-watched taste is not absorbed
 * into a weaker, broader one.
 */
internal fun buildCurioTastes(seeds: List<CurioSeed>, maxTastes: Int = CURIO_MAX_TASTES): List<CurioTaste> {
    if (seeds.isEmpty()) return emptyList()
    val remaining = seeds.sortedByDescending { it.strength }.toMutableList()
    val tastes = mutableListOf<CurioTaste>()

    while (remaining.isNotEmpty() && tastes.size < maxTastes) {
        val head = remaining.removeAt(0)
        val members = mutableListOf(head)
        val sharedGenres = head.genres.mapTo(linkedSetOf(), ::normalize)
        val iterator = remaining.iterator()
        while (iterator.hasNext()) {
            val candidate = iterator.next()
            if (curioAffinity(sharedGenres, candidate.genres) >= CURIO_CLUSTER_THRESHOLD) {
                members += candidate
                sharedGenres += candidate.genres.map(::normalize)
                iterator.remove()
            }
        }
        tastes += CurioTaste(
            name = tasteName(members, sharedGenres),
            seeds = members.sortedBy { it.recency },
            genres = sharedGenres,
        )
    }
    return tastes
}

/**
 * How much of the smaller genre set the two share, 0..1.
 *
 * Unlike Jaccard, a title with many genres is not punished for being detailed: what matters is
 * whether one set is largely covered by the other.
 */
internal fun curioAffinity(left: Set<String>, right: Set<String>): Double {
    if (left.isEmpty() || right.isEmpty()) return 0.0
    val a = left.mapTo(linkedSetOf(), ::normalize)
    val b = right.mapTo(linkedSetOf(), ::normalize)
    return a.intersect(b).size.toDouble() / minOf(a.size, b.size)
}

/**
 * A short, human name for a taste, taken from the genre its members share most.
 *
 * With only one member there is nothing shared, so the title itself names the row; that reads
 * better than inventing a genre label for a single film.
 */
private fun tasteName(members: List<CurioSeed>, genres: Set<String>): String {
    if (members.size == 1) return members.first().name
    val genreSets: List<Set<String>> = members.map { seed ->
        seed.genres.mapTo(linkedSetOf<String>(), ::normalize)
    }
    val shared: Set<String> = genreSets.reduce { a, b -> a.intersect(b).toSet() }
    val label = shared.firstOrNull() ?: genres.firstOrNull()
    return label?.replaceFirstChar { it.uppercase() } ?: "Something new"
}

// ------------------------------------------------------------------------------ scoring

/**
 * Ranks [candidates] against [taste] and returns the best [limit].
 *
 * The score is additive so a strong signal can be seen in it: taste fit dominates, then a direct
 * recommendation from a watched title, then ratings, then the profile's own reactions, then the
 * active mood's gentle nudge and a small daily rotation.
 */
internal fun pickForTaste(
    candidates: List<CurioCandidate>,
    taste: CurioTaste,
    mood: CurioMood = CurioMood.ForYou,
    reactions: CurioReactions = CurioReactions(),
    dismissed: Set<String> = emptySet(),
    rotationSeed: Int = 0,
    nowYear: Int? = null,
    limit: Int = CURIO_ROW_SIZE,
    /** Genres this profile turned down, from the titles it hid. A lean, never a block. */
    dislikedGenres: Map<String, Int> = emptyMap(),
): List<CurioPick> {
    if (limit <= 0 || candidates.isEmpty()) return emptyList()

    val scored = candidates
        .asSequence()
        .filter { it.item.id.isNotBlank() && it.item.name.isNotBlank() }
        .filterNot { it.item.curioKey() in dismissed }
        .filterNot { reactions.isHidden(it.item.curioKey()) }
        .filter { moodAllows(it.item, mood) }
        .distinctBy { it.item.curioKey() }
        .mapNotNull { candidate ->
            val genres = candidate.item.genres.mapTo(linkedSetOf(), ::normalize)
            if (genres.isEmpty()) return@mapNotNull null
            val overlap = genres.intersect(taste.genres.mapTo(linkedSetOf(), ::normalize))
            // A title sharing nothing with the taste has no business in its row.
            if (overlap.isEmpty() && candidate.relatedTo.isEmpty()) return@mapNotNull null

            val tasteFit = taste.seeds.sumOf { seed ->
                val shared = genres.intersect(seed.genres.mapTo(linkedSetOf(), ::normalize)).size
                if (shared == 0) 0.0 else shared.toDouble() / genres.size * seed.strength
            }
            val direct = candidate.relatedTo.isNotEmpty()
            val quality = candidate.item.imdbRating?.toDouble()?.coerceIn(0.0, 10.0)?.div(10.0) ?: 0.0
            val popularity = candidate.item.popularity
                ?.let { (ln1p(it.coerceAtLeast(0.0)) / 12.0).coerceIn(0.0, 1.0) }
                ?: 0.0

            ScoredPick(
                candidate = candidate,
                genres = genres,
                matchedGenre = overlap.firstOrNull(),
                score = tasteFit * 4.0 +
                    (if (direct) 3.0 else 0.0) +
                    quality * 0.25 +
                    popularity * 0.15 +
                    reactions.strength(candidate.item.curioKey()) * 0.75 +
                    moodScore(candidate.item, genres, mood, nowYear) +
                    rotationValue(candidate.item.curioKey(), rotationSeed) +
                    reactions.dislikePenalty(genres, dislikedGenres),
            )
        }
        .sortedWith(compareByDescending<ScoredPick> { it.score }.thenBy { it.candidate.item.name.lowercase() })
        .toList()

    if (scored.isEmpty()) return emptyList()

    // Spread the row across genres rather than returning twelve near-identical titles.
    val picked = mutableListOf<ScoredPick>()
    val deferred = mutableListOf<ScoredPick>()
    for (entry in scored) {
        if (picked.size >= limit) break
        if (picked.any { genreOverlap(entry.genres, it.genres) >= CURIO_DIVERSITY_THRESHOLD }) deferred += entry
        else picked += entry
    }
    if (picked.size < limit) {
        for (entry in deferred) {
            if (picked.size >= limit) break
            picked += entry
        }
    }

    return picked.map { entry ->
        CurioPick(
            item = entry.candidate.item,
            reason = when {
                entry.candidate.relatedTo.isNotEmpty() -> CurioReason.Taste(taste.name)
                mood == CurioMood.HiddenGems && entry.candidate.item.isHiddenGem() -> CurioReason.HiddenGem
                entry.matchedGenre != null -> CurioReason.Genre(entry.matchedGenre)
                else -> CurioReason.Popular
            },
        )
    }
}

/**
 * The genres a profile actually watches, most-watched first.
 *
 * Built from the seeds rather than from a fixed list, so the strip offers "Anime" and "Western"
 * only to someone who watches them, instead of every genre in a catalogue. A viewer with no
 * history has no genres, which is honest: there is nothing to filter by yet.
 */
internal fun curioGenreStrip(seeds: List<CurioSeed>, limit: Int = CURIO_GENRE_STRIP_SIZE): List<String> {
    if (seeds.isEmpty()) return emptyList()
    val counts = HashMap<String, Double>()
    val seen = HashMap<String, Int>()
    seeds.forEach { seed ->
        val share = seed.strength
        seed.genres.map(::normalize).distinct().forEach { genre ->
            counts[genre] = (counts[genre] ?: 0.0) + share
            seen[genre] = (seen[genre] ?: 0) + 1
        }
    }
    // Ordered by weight, then by how many titles carry it: recency alone lets one recent film
    // outrank a genre watched repeatedly, and a strip should lead with the taste seen most.
    return counts.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Double>> { it.value }
                .thenByDescending { seen[it.key] ?: 0 }
                .thenBy { it.key }
        )
        .take(limit)
        .map { it.key }
}

/**
 * A shelf filtered to one genre.
 *
 * Unlike the mood strip, which leans, this restricts: choosing "Horror" means wanting horror, so a
 * title without that genre is not a weaker answer, it is the wrong one.
 */
internal fun filterByGenre(
    candidates: List<CurioCandidate>,
    genre: String?,
): List<CurioCandidate> {
    if (genre.isNullOrBlank()) return candidates
    val wanted = normalize(genre)
    return candidates.filter { candidate ->
        candidate.item.genres.any { normalize(it) == wanted }
    }
}

/**
 * Builds both shelves, each from the tastes of its own kind.
 *
 * Films and series are scored separately because their tastes differ: someone's film history says
 * little about which series to suggest. A kind with no seeds of its own borrows the other's, so a
 * profile that only watches films still gets a series row rather than an empty gap.
 */
internal fun buildCurioDeck(
    candidates: List<CurioCandidate>,
    seeds: List<CurioSeed>,
    mood: CurioMood = CurioMood.ForYou,
    reactions: CurioReactions = CurioReactions(),
    dismissed: Set<String> = emptySet(),
    rotationSeed: Int = 0,
    nowYear: Int? = null,
    rowSize: Int = CURIO_ROW_SIZE,
    dislikedGenres: Map<String, Int> = emptyMap(),
): CurioDeck {
    if (candidates.isEmpty() || seeds.isEmpty()) return CurioDeck()

    fun rowsFor(kind: CurioKind): List<CurioRow> {
        val ownSeeds = seeds.filter { it.kind == kind }.ifEmpty { seeds }
        val ownCandidates = candidates.filter { it.kind == kind }
        if (ownCandidates.isEmpty()) return emptyList()

        val tastes = buildCurioTastes(ownSeeds)
        return tastes.mapNotNull { taste ->
            val picks = pickForTaste(
                candidates = ownCandidates,
                taste = taste,
                mood = mood,
                reactions = reactions,
                dismissed = dismissed,
                rotationSeed = rotationSeed,
                nowYear = nowYear,
                limit = rowSize,
                dislikedGenres = dislikedGenres,
            )
            if (picks.size < CURIO_MIN_ROW_SIZE) null
            else CurioRow(taste = taste, kind = kind, picks = picks)
        }
    }

    return CurioDeck(
        movieRows = rowsFor(CurioKind.Movie),
        seriesRows = rowsFor(CurioKind.Series),
    )
}

// ------------------------------------------------------------------------------ helpers

private data class ScoredPick(
    val candidate: CurioCandidate,
    val genres: Set<String>,
    val matchedGenre: String?,
    val score: Double,
)

/** The stable identity of a title across addons: kind plus id, lowercased. */
internal fun MetaPreview.curioKey(): String = "${type.name.lowercase()}:${id.trim().lowercase()}"

internal fun normalize(value: String): String = value.trim().lowercase()

private fun genreOverlap(left: Set<String>, right: Set<String>): Double {
    if (left.isEmpty() || right.isEmpty()) return 0.0
    val a = left.mapTo(linkedSetOf(), ::normalize)
    val b = right.mapTo(linkedSetOf(), ::normalize)
    return a.intersect(b).size.toDouble() / a.union(b).size
}

/** A title is a hidden gem when it is well rated but nobody has heard of it. */
internal fun MetaPreview.isHiddenGem(): Boolean {
    val rating = imdbRating?.toDouble() ?: return false
    if (rating < CURIO_HIDDEN_GEM_MIN_RATING) return false
    val votes = voteCount
    if (votes != null) return votes in 1..CURIO_HIDDEN_GEM_MAX_VOTES
    val pop = popularity
    return pop == null || pop < CURIO_HIDDEN_GEM_MAX_POPULARITY
}

/**
 * A small, stable daily nudge so the shelf is not identical every day.
 *
 * Deterministic on purpose: the same title must not move around while the user is looking at it,
 * and the rotation has to be reproducible for a test to pin it.
 */
internal fun rotationValue(key: String, rotationSeed: Int): Double {
    if (rotationSeed == 0) return 0.0
    var hash = 2166136261L
    for (character in key) {
        hash = hash xor character.code.toLong()
        hash = (hash * 16777619L) and 0xFFFFFFFFL
    }
    val mixed = (hash xor rotationSeed.toLong()) and 0xFFFFFFFFL
    return (mixed % 1000L) / 1000.0 * CURIO_ROTATION_WEIGHT
}

private fun moodAllows(item: MetaPreview, mood: CurioMood): Boolean {
    if (mood == CurioMood.Family) {
        val rating = item.ageRating?.trim()?.lowercase()
        if (rating != null && rating in CurioAdultRatings) return false
        if (item.genres.any { normalize(it) == "horror" }) return false
    }
    if (mood == CurioMood.Quick) {
        val minutes = runtimeMinutes(item.runtime)
        if (minutes != null && minutes > CURIO_QUICK_MAX_MINUTES && item.isMovie()) return false
    }
    return true
}

private fun moodScore(item: MetaPreview, genres: Set<String>, mood: CurioMood, nowYear: Int?): Double =
    when (mood) {
        CurioMood.ForYou -> 0.0
        CurioMood.Lighter ->
            genres.count { it in CurioLightGenres } * 0.9 - genres.count { it in CurioDarkGenres } * 0.55
        CurioMood.Darker ->
            genres.count { it in CurioDarkGenres } * 0.7 - genres.count { it in CurioLightGenres } * 0.35
        CurioMood.Newer -> {
            val year = releaseYear(item)
            if (year == null || nowYear == null) 0.0 else when (nowYear - year) {
                in Int.MIN_VALUE..1 -> 1.4
                in 2..3 -> 0.9
                in 4..6 -> 0.3
                else -> -0.4
            }
        }
        CurioMood.Older -> {
            val year = releaseYear(item)
            if (year == null || nowYear == null) 0.0 else when {
                nowYear - year >= 20 -> 1.0
                nowYear - year >= 10 -> 0.6
                nowYear - year <= 3 -> -0.6
                else -> 0.0
            }
        }
        CurioMood.HiddenGems -> if (item.isHiddenGem()) 1.5 else -0.4
        CurioMood.Family ->
            (if (item.ageRating?.trim()?.lowercase() in CurioFamilyRatings) 0.9 else 0.0) +
                (if ("family" in genres || "animation" in genres) 0.7 else 0.0)
        CurioMood.International -> when {
            item.language.isNullOrBlank() -> -0.1
            normalize(item.language) in CurioEnglishLanguages -> -0.5
            else -> 1.2
        }
        CurioMood.Quick -> {
            val minutes = runtimeMinutes(item.runtime)
            when {
                minutes == null -> 0.0
                minutes <= CURIO_QUICK_MAX_MINUTES -> 0.6
                minutes <= CURIO_QUICK_MAX_MINUTES + 20 -> -0.6
                else -> -1.6
            }
        }
    }

/** The year a title came out, from the raw date when present, else the release label. */
internal fun releaseYear(item: MetaPreview): Int? {
    val raw = item.rawReleaseDate?.trim().orEmpty()
    if (raw.length >= 4) raw.take(4).toIntOrNull()?.let { if (it in 1888..2200) return it }
    return CurioYearRegex.find(item.releaseInfo?.trim().orEmpty())?.value?.toIntOrNull()
}

/** Minutes from a runtime label such as "1h 42m", "102 min" or "102". */
internal fun runtimeMinutes(runtime: String?): Int? {
    val text = runtime?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    val hours = Regex("(\\d+)\\s*h").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val fromUnit = Regex("(\\d+)\\s*m").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
    val minutes = when {
        fromUnit != null -> fromUnit
        hours > 0 -> 0
        else -> Regex("(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }
    return (hours * 60 + minutes).takeIf { it > 0 }
}

private fun MetaPreview.isMovie(): Boolean = type.name.equals("MOVIE", ignoreCase = true)

internal const val CURIO_SEED_LIMIT = 8
internal const val CURIO_MAX_TASTES = 3
/** Genres offered as a filter: enough to be useful, few enough to scroll with a remote. */
internal const val CURIO_GENRE_STRIP_SIZE = 10
internal const val CURIO_ROW_SIZE = 12
internal const val CURIO_MIN_ROW_SIZE = 3
internal const val CURIO_CLUSTER_THRESHOLD = 0.5
internal const val CURIO_DIVERSITY_THRESHOLD = 0.6
internal const val CURIO_ROTATION_WEIGHT = 0.35
internal const val CURIO_HIDDEN_GEM_MIN_RATING = 7.5
internal const val CURIO_HIDDEN_GEM_MAX_VOTES = 20_000
internal const val CURIO_HIDDEN_GEM_MAX_POPULARITY = 30.0
internal const val CURIO_QUICK_MAX_MINUTES = 100

private val CurioYearRegex = Regex("(18|19|20|21)\\d{2}")
private val CurioLightGenres = setOf("comedy", "family", "animation", "romance", "music")
private val CurioDarkGenres = setOf("horror", "thriller", "crime", "mystery", "drama", "war")
private val CurioEnglishLanguages = setOf("en", "eng", "english")
private val CurioAdultRatings = setOf("r", "tv-ma", "nc-17", "18", "18+", "mature")
private val CurioFamilyRatings = setOf("g", "pg", "tv-g", "tv-y", "tv-y7", "tv-pg", "u", "all", "0+", "6+", "7+")
