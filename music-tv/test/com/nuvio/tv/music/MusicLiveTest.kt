package com.nuvio.tv.music

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.sources.TrackMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Live recordings are told from studio ones, and only chosen when they were asked for. */
class MusicLiveTest {
    private fun song(id: String, title: String, album: String? = null, length: String? = null, artist: String = "Raffi") =
        Song(id, title, artist, null, length, albumName = album)

    @Test
    fun `live recordings`() = listOf(
        "The More We Get Together - Live", "Colors (Live)", "Colors [Live]", "Colors (Live at Wembley)", "Colors - Live From KEXP", "Colors (Live in Paris, 2019)",
        "Colors - Live Version", "Colors - Live / Remastered", "Colors (Recorded Live at the Roxy)", "Colors (Acoustic Live)", "Colors (Official Live Video)",
        "Colors Live at Austin City Limits", "Colors - Live 1999", "Colors (BBC Radio 1 Live Lounge)", "Evidências (Ao Vivo)", "Corazón - En Vivo", "Lithium (MTV Unplugged)",
        "Live Forever (Live at Knebworth)", "Colors (라이브)"
    ).forEach { assertTrue(it, MusicLive.isLive(it)) }

    @Test
    fun `ordinary songs with the word in their name`() = listOf(
        "Live and Let Die", "Live Forever", "Live Forever - Remastered", "Oasis - Live Forever", "Live Like You Were Dying", "Long Live", "Long Live (Taylor's Version)",
        "Let Me Live", "The Way I Live", "Live - Lightning Crashes", "Live Your Life (feat. Rihanna)", "Live in the Moment", "You Only Live Once", "Where I Live",
        "Something (I Want to Live)", "Alive", "Delivery", "Olive Tree", "Stayin' Alive - Remastered", "Live Wire", "We Live in Brooklyn, Baby", "Born to Live (Radio Edit)"
    ).forEach { assertFalse(it, MusicLive.isLive(it)) }

    @Test
    fun `a live album says it for its plain titles`() {
        listOf("Raffi in Concert", "Live at Wembley", "Nirvana Live", "MTV Unplugged in New York", "Greatest Hits (Live)").forEach { assertTrue(it, MusicLive.isLive("Colors", it)) }
        listOf("Singable Songs for the Very Young", "Live Through This", "Long Live", "Alive", "Live It Up").forEach { assertFalse(it, MusicLive.isLive("Colors", it)) }
    }

    @Test
    fun `a Spotify song gets the studio version, and a live one its live version`() {
        val concert = song("concert", "The More We Get Together", "Raffi in Concert", "1:08")
        val live = song("live", "The More We Get Together (Live)", "Raffi in Concert", "1:08")
        val studio = song("studio", "The More We Get Together", "Singable Songs for the Very Young", "1:09")
        val found = listOf(concert, live, studio)
        assertEquals("studio", MusicSpotifyMatcher.sameSong(found, TrackMatcher.Target("The More We Get Together", "Raffi", 68))?.videoId)
        assertEquals("live", MusicSpotifyMatcher.sameSong(found, TrackMatcher.Target("The More We Get Together - Live", "Raffi", 68))?.videoId)
        assertNull(MusicSpotifyMatcher.sameSong(listOf(concert, live), TrackMatcher.Target("The More We Get Together", "Raffi", 68)))
    }

    @Test
    fun `radio leaves live versions out, but never the song it started from nor all there is`() {
        val seed = song("seed", "Colors (Live)")
        val other = song("a", "Baby Beluga (Live)")
        val studio = song("b", "Down by the Bay")
        assertEquals(listOf("seed", "b"), MusicLive.studio(listOf(seed, other, studio), keep = "seed").map { it.videoId })
        assertEquals(listOf("seed", "a"), MusicLive.studio(listOf(seed, other), keep = "seed").map { it.videoId })
        assertEquals(listOf("b", "a"), MusicLive.last(listOf(other, studio), "raffi").map { it.videoId })
        assertEquals(listOf("a", "b"), MusicLive.last(listOf(other, studio), "raffi live").map { it.videoId })
    }
}
