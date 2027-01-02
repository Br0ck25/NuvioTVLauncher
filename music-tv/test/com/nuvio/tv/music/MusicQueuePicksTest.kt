package com.nuvio.tv.music

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.music.bitchord.data.model.Song
import com.nuvio.tv.youtube.AccountScope
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Songs put in the queue play next, in the order they were picked; the rest of a station or an album only follows them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MusicScreenTestApp::class)
class MusicQueuePicksTest {
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private fun song(id: String) = Song(id, id, "Raffi", null)
    private val next get() = MusicPlayer.state.value.run { queue.drop(index + 1).map { it.videoId } }

    private fun open() {
        val opening = CoroutineScope(Dispatchers.Main).launch { MusicRuntime.attach(1, AccountScope.MUSIC) { it.musicSpotify.app = app } }
        repeat(500) { if (!opening.isCompleted) { Thread.sleep(10); ShadowLooper.idleMainLooper() } }
        MusicPlayer.init(app)
    }

    @Before fun start() {
        mockkObject(MusicSecurePreferencesStore.Companion)
        every { MusicSecurePreferencesStore.create(any(), any()) } answers { app.getSharedPreferences(secondArg(), Context.MODE_PRIVATE) }
        open()
        MusicPlayer.playQueue((1..20).map { song("s$it") })
        ShadowLooper.idleMainLooper()
    }

    @After fun close() {
        MusicRuntime.current?.close(app)
        unmockkAll()
    }

    @Test fun `the first song added is next, and the second follows it`() {
        assertEquals(QueueAddResult.ADDED, MusicPlayer.enqueue(song("a")))
        MusicPlayer.enqueue(song("b"))
        assertEquals(listOf("a", "b", "s2", "s3"), next.take(4))
        // One that the station has further on is moved up; one that was picked keeps its place.
        MusicPlayer.enqueue(song("s9"))
        assertEquals(QueueAddResult.ALREADY_QUEUED, MusicPlayer.enqueue(song("a")))
        assertEquals(listOf("a", "b", "s9", "s2"), next.take(4))
        assertEquals(1, next.count { it == "s9" })
        // Play Next goes before them all.
        MusicPlayer.enqueueNext(song("now"))
        MusicPlayer.enqueue(song("c"))
        assertEquals(listOf("now", "a", "b", "s9", "c", "s2"), next.take(6))
    }

    @Test fun `it goes on as they play`() {
        MusicPlayer.enqueue(song("a"))
        MusicPlayer.enqueue(song("b"))
        MusicPlayer.next()
        ShadowLooper.idleMainLooper()
        assertEquals("a", MusicPlayer.state.value.song?.videoId)
        MusicPlayer.enqueue(song("c"))
        assertEquals(listOf("b", "c", "s2"), next.take(3))
        repeat(3) { MusicPlayer.next(); ShadowLooper.idleMainLooper() }
        MusicPlayer.enqueue(song("d"))
        assertEquals(listOf("d", "s3"), next.take(2))
    }

    @Test fun `shuffle leaves them in front, and without it they are still there`() {
        MusicPlayer.enqueue(song("a"))
        MusicPlayer.enqueue(song("b"))
        MusicPlayer.setShuffle(true)
        assertEquals(listOf("a", "b"), next.take(2))
        MusicPlayer.enqueue(song("c"))
        assertEquals(listOf("a", "b", "c"), next.take(3))
        assertEquals(22, next.size)
        MusicPlayer.setShuffle(false)
        assertEquals(listOf("a", "b", "c") + (2..20).map { "s$it" }, next)
    }

    @Test fun `a song moved up by hand counts as picked, and the app knows them after a restart`() {
        MusicPlayer.enqueue(song("a"))
        MusicPlayer.moveUpcoming(2, -1)
        assertEquals(listOf("s2", "a"), next.take(2))
        MusicPlayer.persistNow()
        MusicRuntime.current?.close(app)
        open()
        ShadowLooper.idleMainLooper()
        MusicPlayer.enqueue(song("b"))
        assertEquals(listOf("s2", "a", "b", "s3"), next.take(4))
    }

    @Test fun `another album starts without them`() {
        MusicPlayer.enqueue(song("a"))
        MusicPlayer.playQueue(listOf(song("x"), song("y")))
        ShadowLooper.idleMainLooper()
        MusicPlayer.enqueue(song("z"))
        assertEquals(listOf("z", "y"), next)
    }
}
