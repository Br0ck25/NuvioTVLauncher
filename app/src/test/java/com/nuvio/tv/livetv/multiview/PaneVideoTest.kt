package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.domain.model.WatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PaneVideoTest {
    private val episodes = listOf(PaneEpisode(0, 1, "special", null)) + (1..2).flatMap { s -> (1..3).map { PaneEpisode(s, it, "$s-$it", null) } }

    private fun progress(season: Int, episode: Int, part: Float, at: Long) = (season to episode) to WatchProgress(
        contentId = "show", contentType = "series", name = "Show", poster = null, backdrop = null, logo = null, videoId = "$season-$episode",
        season = season, episode = episode, episodeTitle = null, position = (part * 1000).toLong(), duration = 1000, lastWatched = at,
    )

    private fun next(vararg progress: Pair<Pair<Int, Int>, WatchProgress>, watched: Set<Pair<Int, Int>> = emptySet()) =
        nextPaneEpisode(episodes, progress.toMap(), watched)?.id

    @Before fun fresh() = PaneVideos.newVisit()

    @Test fun `a show starts with its first episode, not a special`() = assertEquals("1-1", next())

    @Test fun `a show goes on with the episode being watched`() = assertEquals("1-2", next(progress(1, 2, 0.4f, 5), progress(1, 1, 1f, 4)))

    @Test fun `after a finished episode comes the next, over the end of a season`() = assertEquals("2-1", next(progress(1, 3, 1f, 5)))

    @Test fun `episodes marked watched are passed over`() = assertEquals("1-3", next(watched = setOf(1 to 1, 1 to 2)))

    @Test fun `a show seen to its end starts over`() = assertEquals("1-1", next(watched = (1..2).flatMap { s -> (1..3).map { s to it } }.toSet()))

    @Test fun `a show without episodes has nothing to play`() = assertNull(nextPaneEpisode(emptyList(), emptyMap(), emptySet()))

    @Test
    fun `a video stands for itself as a channel and is found by its tag`() {
        val video = PaneVideo.nuTube("abc", "A Video", "Someone", null)
        val channel = PaneVideos.remember(1, video)
        assertTrue(channel.isPaneVideo && PaneVideo.isKey(channel.key) && PaneVideo.isNuTube(channel.key))
        assertEquals(video, PaneVideos.find(1, channel.key))
        assertNull("another profile does not see it", PaneVideos.find(2, channel.key))
    }

    @Test
    fun `a finished video waits until it is played again, and counts as watched once per playing`() {
        PaneVideos.keepPlace(1, "k", 5_000)
        PaneVideos.finish(1, "k")
        assertTrue(PaneVideos.isFinished(1, "k"))
        assertNull(PaneVideos.place(1, "k"))
        assertTrue(PaneVideos.countWatched(1, "k"))
        assertFalse(PaneVideos.countWatched(1, "k"))
        PaneVideos.playAgain(1, "k")
        assertFalse(PaneVideos.isFinished(1, "k"))
        assertTrue(PaneVideos.countWatched(1, "k"))
    }

    @Test
    fun `a new visit forgets where panes stood`() {
        PaneVideos.keepPlace(1, "k", 5_000)
        PaneVideos.setPaused(1, "k", true)
        PaneVideos.newVisit()
        assertNull(PaneVideos.place(1, "k"))
        assertFalse(PaneVideos.isPaused(1, "k"))
    }
}
