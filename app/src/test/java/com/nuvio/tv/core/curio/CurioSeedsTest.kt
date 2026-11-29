package com.nuvio.tv.core.curio

import com.nuvio.tv.domain.model.WatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Turning watch history into taste anchors.
 *
 * The rules worth guarding are the ones a user would feel immediately: a show they watched ten
 * episodes of must not fill the shelf's whole history, and a film they abandoned after two
 * minutes must not pull as hard as one they finished.
 */
class CurioSeedsTest {

    private fun progress(
        id: String,
        name: String,
        contentType: String = "movie",
        season: Int? = null,
        episode: Int? = null,
        position: Long = 1000L,
        duration: Long = 10_000L,
        lastWatched: Long = 0L,
    ) = WatchProgress(
        contentId = id,
        contentType = contentType,
        name = name,
        poster = null,
        backdrop = null,
        logo = null,
        videoId = "$id:${season ?: 0}:${episode ?: 0}",
        season = season,
        episode = episode,
        episodeTitle = null,
        position = position,
        duration = duration,
        lastWatched = lastWatched,
    )

    @Test
    fun `ten episodes of one show are one seed, not ten`() {
        val history = (1..10).map {
            progress("tt1", "Frieren", "series", season = 1, episode = it, lastWatched = it.toLong())
        }

        val seeds = CurioSeeds.build(history)

        assertEquals(1, seeds.size)
        assertEquals("tt1", seeds.single().id)
    }

    @Test
    fun `the newest show comes first`() {
        val seeds = CurioSeeds.build(
            listOf(
                progress("old", "Older", lastWatched = 100L),
                progress("new", "Newer", lastWatched = 900L),
            )
        )

        assertEquals("new", seeds.first().id)
        assertEquals(0, seeds.first().recency)
    }

    @Test
    fun `a finished film weighs more than one abandoned early`() {
        val finished = CurioSeeds.build(
            listOf(progress("a", "Finished", position = 9_800L, duration = 10_000L))
        ).single()
        val abandoned = CurioSeeds.build(
            listOf(progress("b", "Abandoned", position = 200L, duration = 10_000L))
        ).single()

        assertTrue(
            "finished ${finished.weight} should beat abandoned ${abandoned.weight}",
            finished.weight > abandoned.weight,
        )
    }

    @Test
    fun `a loved title outweighs an unrated one`() {
        val history = listOf(progress("a", "Loved"), progress("b", "Plain"))
        val plain = CurioSeeds.build(history).first { it.id == "b" }
        val loved = CurioSeeds.build(history, reactions = CurioReactions(loved = setOf("movie:a")))
            .first { it.id == "a" }

        assertTrue("loved ${loved.weight} should beat plain ${plain.weight}", loved.weight > plain.weight)
    }

    @Test
    fun `a dismissed title is not a seed`() {
        val seeds = CurioSeeds.build(
            listOf(progress("a", "Hidden"), progress("b", "Kept")),
            dismissed = setOf("movie:a"),
        )

        assertEquals(listOf("b"), seeds.map { it.id })
    }

    @Test
    fun `no more seeds are offered than the shelf can use`() {
        val history = (1..20).map { progress("tt$it", "Film $it", lastWatched = it.toLong()) }

        assertEquals(CURIO_SEED_LIMIT, CurioSeeds.build(history).size)
    }

    @Test
    fun `a series is recognised from its episodes even when the type says movie`() {
        val seeds = CurioSeeds.build(
            listOf(progress("tt1", "Show", contentType = "movie", season = 1, episode = 1))
        )

        assertEquals(CurioKind.Series, seeds.single().kind)
    }

    @Test
    fun `an empty history makes no seeds`() {
        assertTrue(CurioSeeds.build(emptyList()).isEmpty())
    }

    @Test
    fun `a title with no name is skipped rather than shown blank`() {
        val seeds = CurioSeeds.build(
            listOf(progress("a", ""), progress("b", "Fine"))
        )

        assertEquals(listOf("b"), seeds.map { it.id })
    }

    @Test
    fun `a film and a show sharing an id stay separate`() {
        val seeds = CurioSeeds.build(
            listOf(
                progress("tt1", "Film", contentType = "movie"),
                progress("tt1", "Show", contentType = "series", season = 1, episode = 1),
            )
        )

        // The show's episode counts, and the film is its own taste, so both survive.
        assertEquals(2, seeds.size)
    }
}
