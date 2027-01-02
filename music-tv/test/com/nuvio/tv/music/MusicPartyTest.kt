package com.nuvio.tv.music

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.music.spotifyweb.SpotifyTrack
import com.nuvio.tv.youtube.AccountScope
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CompletableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** The Listening Party's web page: what guests find goes into the queue under their name, from a search or their own playlist. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MusicScreenTestApp::class)
class MusicPartyTest {
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var page: String

    @Before fun openParty() {
        mockkObject(MusicSecurePreferencesStore.Companion, YtMusicRepository, DeviceIpAddress, MusicPartyPlaylist.Companion)
        every { MusicSecurePreferencesStore.create(any(), any()) } answers { app.getSharedPreferences(secondArg(), Context.MODE_PRIVATE) }
        every { DeviceIpAddress.get(any()) } returns "127.0.0.1"
        coEvery { YtMusicRepository.search(any(), any()) } answers {
            val words = firstArg<String>()
            Result.success(if ("missing" in words.lowercase()) emptyList() else listOf(SearchResult.Track(Song("yt-lanterns", "Paper Lanterns", "June Avenue", null))))
        }
        coEvery { MusicPartyPlaylist.read(any()) } returns null
        coEvery { MusicPartyPlaylist.read(MINE) } returns MusicPartyPlaylist("Road Trip", listOf(SpotifyTrack("t1", "Paper Lanterns", "June Avenue"), SpotifyTrack("t2", "Missing Song", "Nobody")).map { it.toPendingSong() })
        val opening = CoroutineScope(Dispatchers.Main).launch { MusicRuntime.attach(1, AccountScope.MUSIC) { it.musicSpotify.app = app } }
        waitFor { opening.isCompleted }
        MusicPlayer.init(app)
        MusicPartyManager.start(app)
        page = MusicPartyManager.state.value.url!!
    }

    @After fun close() {
        MusicPartyManager.stop()
        MusicRuntime.current?.close(app)
        unmockkAll()
    }

    private fun waitFor(done: () -> Boolean) {
        repeat(500) { if (!done()) { Thread.sleep(10); ShadowLooper.idleMainLooper() } }
        assertTrue(done())
    }

    /** From another thread, as the page puts songs into the queue on this one. */
    private fun ask(what: String, vararg body: Pair<String, String>): JSONObject {
        val answer = CompletableFuture.supplyAsync {
            val to = URL(page + "api/" + what).openConnection() as HttpURLConnection
            if (body.isNotEmpty()) {
                to.requestMethod = "POST"
                to.doOutput = true
                to.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                to.outputStream.use { it.write(JSONObject(body.toMap()).toString().toByteArray()) }
            }
            JSONObject(to.inputStream.bufferedReader().readText())
        }
        waitFor { answer.isDone }
        return answer.get()
    }

    @Test fun `the page has all its words`() {
        val html = CompletableFuture.supplyAsync { URL(page).readText() }.get()
        assertFalse("{{" in html)
        assertTrue("Listening Party" in html)
    }

    @Test fun `a song a guest finds is queued under their name, and only they can take it off`() {
        MusicPlayer.enqueue(Song("first", "Harbour Lights", "The Night Ferries", null))
        assertEquals("name", ask("add", "videoId" to "yt-lanterns", "guestId" to "g1").getString("status"))
        assertEquals("unknown", ask("add", "videoId" to "yt-lanterns", "guestId" to "g1", "name" to "Zoë").getString("status")) // Not found on the page
        assertEquals("yt-lanterns", ask("search?q=paper").getJSONArray("songs").getJSONObject(0).getString("videoId"))
        assertTrue(ask("add", "videoId" to "yt-lanterns", "guestId" to "g1", "name" to "Zoë").getBoolean("ok"))
        assertEquals("Zoë", MusicPartyManager.addedBy("yt-lanterns"))
        assertEquals(listOf("Zoë"), InAppMusic.party().guests)
        assertEquals("Zoë", ask("state?guestId=g1").getJSONArray("queue").getJSONObject(0).getString("addedBy"))
        assertFalse(ask("remove", "videoId" to "yt-lanterns", "guestId" to "g2").getBoolean("ok"))
        assertTrue(ask("remove", "videoId" to "yt-lanterns", "guestId" to "g1").getBoolean("ok"))
        assertEquals(1, MusicPlayer.state.value.queue.size)
    }

    @Test fun `guests' songs play next in the order they came, before the rest of a station`() {
        fun song(id: String) = Song(id, id, "Raffi", null)
        MusicPlayer.playQueue((1..30).map { song("station$it") }, 0)
        fun next() = MusicPlayer.state.value.run { queue.drop(index + 1).map { it.videoId } }
        assertEquals(QueueAddResult.ADDED, MusicPartyManager.addForGuest(song("looby"), "John", ""))
        MusicPartyManager.addForGuest(song("bubbles"), "Mia", "")
        MusicPartyManager.addForGuest(song("station20"), "Theo", "")
        assertEquals(listOf("looby", "bubbles", "station20", "station2"), next().take(4))
        assertEquals(32, MusicPlayer.state.value.queue.size)
        assertEquals("not moved back", QueueAddResult.ALREADY_QUEUED, MusicPartyManager.addForGuest(song("looby"), "Theo", ""))
        assertEquals("John", MusicPartyManager.addedBy("looby"))
    }

    @Test fun `who opens the page has joined, once and under their newest name`() {
        ask("state?guestId=g1&name=")
        assertEquals(0, InAppMusic.party().joined)
        ask("state?guestId=g1&name=Larry")
        ask("state?guestId=g2&name=Mia")
        ask("state?guestId=g1&name=Lars")
        ask("state?guestId=g1&name=Lars")
        assertEquals(2, InAppMusic.party().joined)
        assertEquals(listOf("Lars", "Mia"), InAppMusic.party().guests)
    }

    @Test fun `a guest's own playlist opens, and its songs are found in Music`() {
        assertEquals("unknown", ask("playlist", "link" to "https://music.amazon.com/user-playlists/a1").getString("status"))
        assertEquals("private", "", ask("playlist", "link" to "https://www.deezer.com/en/playlist/1").optString("status"))
        val list = ask("playlist", "link" to MINE)
        assertEquals("Road Trip", list.getString("name"))
        val ids = (0..1).map { list.getJSONArray("songs").getJSONObject(it).getString("videoId") }
        assertEquals("yt-lanterns", ask("add", "videoId" to ids[0], "guestId" to "g1", "name" to "Alex").getString("videoId"))
        assertEquals("unknown", ask("add", "videoId" to ids[1], "guestId" to "g1", "name" to "Alex").getString("status"))
        assertEquals(listOf("yt-lanterns"), MusicPlayer.state.value.queue.map { it.videoId })
    }

    @Test fun `nobody adds songs while the party is locked, and Clear Queue forgets who did`() {
        ask("search?q=paper")
        MusicPartyManager.setLocked(true)
        assertEquals("locked", ask("add", "videoId" to "yt-lanterns", "guestId" to "g1", "name" to "Alex").getString("status"))
        MusicPartyManager.setLocked(false)
        assertTrue(ask("add", "videoId" to "yt-lanterns", "guestId" to "g1", "name" to "Alex").getBoolean("ok"))
        InAppMusic.changeParty(com.nuvio.tv.core.tvlink.PartyChange.CLEAR)
        assertEquals(0, InAppMusic.party().added)
        assertEquals("still there", listOf("Alex"), InAppMusic.party().guests)
    }

    @Test fun `a playlist's page is read from its link`() {
        assertEquals("https://open.spotify.com/embed/playlist/37i9dQZF1DX4o1oenSJRJd", MusicPartyPlaylist.pageOf("Listen: https://open.spotify.com/intl-de/playlist/37i9dQZF1DX4o1oenSJRJd?si=abc"))
        assertEquals("https://open.spotify.com/embed/album/4LH4d3cOWNNsVw41Gqt2kv", MusicPartyPlaylist.pageOf("spotify:album:4LH4d3cOWNNsVw41Gqt2kv"))
        assertNull(MusicPartyPlaylist.pageOf("https://evil.example/open.spotify.com.playlist"))
        val data = """{"props":{"pageProps":{"state":{"data":{"entity":{"name":"Mine","trackList":[{"uri":"spotify:track:a1","title":"Song","subtitle":"One,\u00a0Two","duration":211160},{"uri":"spotify:episode:e1","title":"Talk"}]}}}}}}"""
        val list = MusicPartyPlaylist.parse(MINE, """<html><script id="__NEXT_DATA__" type="application/json">$data</script></html>""")!!
        assertEquals("Mine", list.name)
        assertEquals(listOf(SpotifyTrack("a1", "Song", "One, Two", durationMs = 211160).toPendingSong()), list.songs)
        assertNull(MusicPartyPlaylist.parse(MINE, "<html></html>"))
    }

    @Test fun `links are known as each music app shares them`() {
        fun page(link: String) = MusicPartyPlaylist.pageOf(link)
        assertEquals("https://music.apple.com/dk/playlist/writing-list/pl.u-GLbRF8VkGA1", page("https://music.apple.com/dk/playlist/writing-list/pl.u-GLbRF8VkGA1?l=da"))
        assertEquals("https://music.apple.com/us/album/1989/1708308989", page("music.apple.com/us/album/1989/1708308989?i=17"))
        assertEquals("https://embed.tidal.com/playlists/36ea71a8-445e-41a4-82ab-6628c581535d", page("https://tidal.com/browse/playlist/36ea71a8-445e-41a4-82ab-6628c581535d?u"))
        assertEquals("https://embed.tidal.com/albums/17927863", page("https://tidal.com/album/some-things-deluxe/17927863"))
        assertEquals("https://embed.tidal.com/albums/17927863", page("https://listen.tidal.com/album/17927863/track/17927864"))
        assertEquals("https://api.deezer.com/playlist/908622995", page("https://www.deezer.com/en/playlist/908622995?utm_source=x"))
        assertEquals("https://link.deezer.com/s/30abcDEF", page("Hear this: https://link.deezer.com/s/30abcDEF"))
        for (link in listOf("https://music.youtube.com/playlist?list=PLabc_-1&si=x", "https://www.youtube.com/watch?v=a&list=PLabc", "https://youtu.be/a?list=PLabc")) assertTrue(link, MusicPartyPlaylist.knows(link))
        for (link in listOf("https://music.youtube.com/watch?v=abc", "https://tidal.com/track/1", "https://evil.example/www.deezer.com/en/playlist/1", "https://notdeezer.com/playlist/1", "http://192.168.1.1/")) assertFalse(link, MusicPartyPlaylist.knows(link))
    }

    @Test fun `Apple Music, Tidal and Deezer list their songs`() {
        val apple = """{"data":[{"data":{"sections":[{"itemKind":"containerDetailHeaderLockup","items":[{"title":"Mine","artwork":{"dictionary":{"url":"https://a/{w}x{h}bb.{f}"}}}]},
            {"itemKind":"trackLockup","items":[{"title":"Song","artistName":"One & Two","duration":219080,"tertiaryLinks":[{"title":"Album"}],"artwork":null,"contentDescriptor":{"identifiers":{"storeAdamID":"14"}}}]}]}}]}"""
        val tidal = """<script>window.tidalMediaSessionMetadata={"7":{"album":"Album","artist":"One","artwork":[{"sizes":"320x320","src":"https://t/320.jpg"}],"title":"Song"}};</script>
            <h1><a>Mine</a></h1><list-item product-id="7" product-type="track"><span slot="title">Song</span><span slot="artist"></span><time slot="duration">3:41</time></list-item>"""
        val deezer = """{"title":"Mine","tracks":{"data":[{"id":9,"title":"Song","duration":221,"artist":{"name":"One"},"album":{"title":"Album","cover_medium":"https://d/c.jpg"}}]}}"""
        val lists = listOf(
            MusicPartyPlaylist.parse("https://music.apple.com/us/playlist/a/pl.1", "<script type=\"application/json\" id=\"serialized-server-data\">$apple</script>")!! to "https://a/300x300bb.jpg",
            MusicPartyPlaylist.parse("https://tidal.com/playlist/36ea71a8-445e-41a4-82ab-6628c581535d", tidal)!! to "https://t/320.jpg",
            MusicPartyPlaylist.parse("https://www.deezer.com/playlist/9", deezer)!! to "https://d/c.jpg"
        )
        for ((list, cover) in lists) {
            val song = list.songs.single()
            assertEquals("Mine", list.name)
            assertEquals(listOf("Song", "Album", cover), listOf(song.title, song.albumName, song.thumbnailUrl))
            assertTrue(song.artist.startsWith("One") && song.durationText in listOf("3:39", "3:41") && song.isElsewhere)
        }
        assertNull("private or gone", MusicPartyPlaylist.parse("https://www.deezer.com/playlist/9", """{"error":{"code":800}}"""))
    }

    @Test fun `a song from another music app is found in Music by its names`() {
        coEvery { MusicPartyPlaylist.read(any()) } returns MusicPartyPlaylist("Mine", listOf(SpotifyTrack("", "Paper Lanterns", "June Avenue").toPendingSong().copy(videoId = "elsewhere:tidal:7")))
        val id = ask("playlist", "link" to "https://tidal.com/album/7").getJSONArray("songs").getJSONObject(0).getString("videoId")
        assertEquals("yt-lanterns", ask("add", "videoId" to id, "guestId" to "g1", "name" to "Alex").getString("videoId"))
    }

    private companion object { const val MINE = "https://open.spotify.com/playlist/37i9dQZF1DX4o1oenSJRJd" }
}
