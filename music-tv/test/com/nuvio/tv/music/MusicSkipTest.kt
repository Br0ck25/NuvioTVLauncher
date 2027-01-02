package com.nuvio.tv.music

import android.content.Context
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.ServiceManager
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.nuvio.tv.livetv.record.LiveTvNotice
import com.nuvio.tv.music.spotifyweb.SpotifyTrack
import com.nuvio.tv.youtube.AccountScope
import com.nuvio.tv.youtube.YouTubeAccountScopes
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.reactivex.Observable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Songs that can't be played are left out, and play goes on with the next one that can. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MusicScreenTestApp::class)
class MusicSkipTest {
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private val testOver = CountDownLatch(1)
    private var offline = false
    private val asked = java.util.Collections.synchronizedList(ArrayList<String>())
    private val state get() = MusicPlayer.state.value

    private fun song(id: String) = Song(id, "Song $id", "Singer", null, "3:00")
    private fun songs(vararg ids: String) = ids.map(::song)

    /** Songs called "bad…" can't be played; the others go on loading, which is as far as a test without sound gets. */
    private fun answer(id: String): Observable<MediaItemFormatInfo> {
        asked += id
        if (offline) throw RuntimeException(UnknownHostException("youtube"))
        if (!id.startsWith("bad")) testOver.await(60, TimeUnit.SECONDS)
        return Observable.just(mockk(relaxed = true) {
            every { isUnplayable } returns true
            every { playabilityReason } returns "This video is private"
        })
    }

    @Before fun openMusic() {
        mockkObject(MusicSecurePreferencesStore.Companion)
        every { MusicSecurePreferencesStore.create(any(), any()) } answers { app.getSharedPreferences(secondArg(), Context.MODE_PRIVATE) }
        mockkObject(YtMusicRepository)
        coEvery { YtMusicRepository.search(any(), any()) } answers {
            val number = Regex("number (\\d+)", RegexOption.IGNORE_CASE).find(firstArg<String>())?.groupValues?.get(1)?.toInt() ?: 0
            Result.success(if (number < 13) emptyList() else listOf(SearchResult.Track(Song("yt$number", "Song Number $number", "Artist $number", null))))
        }
        val items = mockk<MediaItemService> { every { getFormatInfoObserve(any<String>()) } answers { answer(firstArg()) } }
        mockkObject(YouTubeAccountScopes)
        every { YouTubeAccountScopes.engine(any(), any()) } returns mockk<ServiceManager>(relaxed = true) { every { mediaItemService } returns items }
        val opening = CoroutineScope(Dispatchers.Main).launch { MusicRuntime.attach(1, AccountScope.MUSIC) { it.musicSpotify.app = app } }
        until { opening.isCompleted }
        MusicPlayer.init(app)
        MusicSpotifyWebSession.init(app)
        MusicSettings.setAutoplay(false)
    }

    @After fun closeMusic() {
        testOver.countDown()
        LiveTvNotice.current.value?.let(LiveTvNotice::clear)
        MusicRuntime.current?.close(app)
        unmockkAll()
    }

    private fun until(what: () -> Boolean) {
        repeat(400) { if (!what()) { Thread.sleep(20); ShadowLooper.idleMainLooper(20, TimeUnit.MILLISECONDS) } }
        assertTrue("$asked ${listOf(state.song?.videoId, state.index, state.error, state.isBuffering)}", what())
    }

    /** What the player says once sound comes out. */
    private fun sounds() {
        val listener = MusicPlayerStore::class.java.getDeclaredField("playerListener").apply { isAccessible = true }.get(MusicPlayer) as Player.Listener
        listener.onIsPlayingChanged(true)
    }

    @Test fun `the next song that can be played plays, and a note names the ones left out`() {
        MusicPlayer.playQueue(songs("bad1", "bad2", "good", "last"), 0)
        until { state.song?.videoId == "good" }
        assertNull(state.error)
        assertEquals(4, state.queue.size)
        assertNull(LiveTvNotice.current.value)
        sounds()
        assertEquals("Skipped, couldn't be played: Song bad1, Song bad2", LiveTvNotice.current.value?.text)
        assertEquals(LiveTvNotice.current.value?.text, state.skipped)
        ShadowLooper.idleMainLooper(7, TimeUnit.SECONDS)
        assertNull(state.skipped)
    }

    @Test fun `it stops after five in a row, and Play goes on from there`() {
        MusicPlayer.playQueue((1..12).map { song("bad$it") }, 0)
        until { state.error != null }
        assertEquals("bad5", state.song?.videoId)
        assertEquals("Several songs in a row couldn't be played, so Music stopped.", state.error)
        assertEquals(false, state.isBuffering)
        MusicPlayer.toggle()
        until { state.error != null && state.index > 4 }
        assertEquals("bad9", state.song?.videoId)
    }

    @Test fun `without a connection it goes back to the song that failed first`() {
        offline = true
        val queue = (1..9).map { song("song$it") }
        MusicPlayer.playQueue(queue, 0)
        until { state.error != null }
        assertEquals("song1", state.song?.videoId)
        assertEquals(0, state.index)
        assertTrue(state.error, "connection" in state.error.orEmpty().lowercase())
        offline = false
        asked.clear()
        MusicPlayer.toggle()
        until { asked.isNotEmpty() }
        assertEquals("song1", asked.first())
    }

    @Test fun `the last song stops with its reason, or starts over with Repeat All`() {
        MusicPlayer.playQueue(songs("good", "bad"), 1)
        until { state.error != null }
        assertEquals(listOf("bad", "This track is private."), listOf(state.song?.videoId, state.error))
        MusicPlayer.setRepeatMode(RepeatMode.ALL)
        MusicPlayer.toggle()
        until { state.song?.videoId == "good" }
    }

    @Test fun `Repeat All stops once every song had its turn`() {
        MusicPlayer.setRepeatMode(RepeatMode.ALL)
        MusicPlayer.playQueue(songs("bad1", "bad2", "bad3"), 1)
        until { state.error != null }
        assertEquals(listOf("bad2", "bad3", "bad1"), asked.distinct())
        assertEquals("bad1", state.song?.videoId)
    }

    @Test fun `Repeat One moves on from a song that can't be played`() {
        MusicPlayer.setRepeatMode(RepeatMode.ONE)
        MusicPlayer.playQueue(songs("bad", "good"), 0)
        until { state.song?.videoId == "good" }
    }

    @Test fun `with shuffle the next song of the shuffled queue plays`() {
        MusicPlayer.setShuffle(true)
        MusicPlayer.playQueue(songs("one", "two", "bad", "three"), 2)
        until { state.index == 1 }
        assertEquals(state.queue[1], state.song)
        assertEquals("bad", state.queue[0].videoId)
    }

    @Test fun `after the last song Autoplay's radio goes on without it`() {
        MusicSettings.setAutoplay(true)
        coEvery { YtMusicRepository.radio("bad", any()) } returns Result.success(songs("bad", "like1", "like2"))
        MusicPlayer.playQueue(songs("bad"), 0)
        until { state.song?.videoId == "like1" }
        assertEquals(listOf("like1", "like2"), state.queue.map { it.videoId })
    }

    @Test fun `a radio that can't be had leaves the song's own reason`() {
        MusicSettings.setAutoplay(true)
        coEvery { YtMusicRepository.radio("bad", any()) } returns Result.failure(IllegalStateException("no"))
        MusicPlayer.playQueue(songs("bad"), 0)
        until { state.error != null }
        assertEquals("This track is private.", state.error)
        assertEquals(false, state.isBuffering)
    }

    @Test fun `a song that only gets ready behind its video stays`() {
        MusicPlayer.playQueue(songs("good", "bad", "last"), 0)
        MusicPlayer.jumpTo(1, play = false)
        until { state.error != null }
        assertEquals("bad", state.song?.videoId)
    }

    @Test fun `an album with many songs YouTube Music doesn't have still reaches the one it has`() {
        MusicPlayer.playQueue((1..14).map { SpotifyTrack("t$it", "Song Number $it", "Artist $it").toPendingSong() }, 0)
        until { state.song?.videoId == "yt13" }
        assertNull(state.error)
        sounds()
        assertEquals("Skipped, couldn't be played: Song Number 10, Song Number 11, Song Number 12", LiveTvNotice.current.value?.text)
    }
}
