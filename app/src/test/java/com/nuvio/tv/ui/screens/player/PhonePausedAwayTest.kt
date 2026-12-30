package com.nuvio.tv.ui.screens.player

import androidx.media3.exoplayer.ExoPlayer
import com.nuvio.tv.data.local.InternalPlayerEngine
import com.nuvio.tv.youtube.YouTubeProgress
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

/** A nuTube video paused when its phone is left ([releaseWhenAway]). */
class PhonePausedAwayTest {
    private val lifecycle = "com.nuvio.tv.ui.screens.player.PlayerRuntimeControllerLifecycleKt"
    private val player = mockk<ExoPlayer>(relaxed = true) { every { currentPosition } returns 34_000L }

    @Before fun setUp() {
        mockkStatic(lifecycle)
        every { any<PlayerRuntimeController>().releasePlayer(any(), any()) } just Runs
    }

    @After fun tearDown() = unmockkStatic(lifecycle)

    private fun TestScope.video(away: Boolean = true, id: String = YouTubeProgress.ID_PREFIX + "aqz-KE-bpKQ", leftAt: Long = 0L) = mockk<PlayerRuntimeController>(relaxed = true).also {
        every { it.scope } returns backgroundScope
        every { it._uiState } returns MutableStateFlow(PlayerUiState())
        every { it.currentInternalPlayerEngine } returns InternalPlayerEngine.EXOPLAYER
        every { it.currentStreamUrl } returns "https://example.test/video"
        every { it.contentId } returns id
        every { it._exoPlayer } returns player
        every { it.isInBackground } returns away
        every { it.pendingBackgroundCrashRecovery } returns false
        every { it.leftPausedAtMs } returns leftAt
    }

    private fun released(video: PlayerRuntimeController, times: Int) =
        verify(exactly = times) { video.releasePlayer(flushPlaybackState = false, keepTorrentStream = any()) }

    @Test fun `after a while away it gives up its player and keeps its place`() = runTest {
        val video = video()
        video.releaseWhenAway(1_000L)
        advanceTimeBy(PAUSED_AWAY_MS - 1)
        released(video, 0)
        advanceTimeBy(2)
        runCurrent()
        released(video, 1)
        verify { video.backgroundCrashSavedPositionMs = 34_000L }
        verify { video.pendingBackgroundCrashRecovery = true }
    }

    @Test fun `back at once, nothing is loaded again`() = runTest {
        val video = video(away = false, leftAt = 1_000L)
        video.releaseIfWasAway(1_000L + PAUSED_AWAY_MS - 1)
        released(video, 0)
    }

    @Test fun `frozen meanwhile, it is loaded again on the way back`() = runTest {
        val video = video(away = false, leftAt = 1_000L)
        video.releaseIfWasAway(60_000L)
        released(video, 1)
    }

    @Test fun `a film stays as it is`() = runTest {
        val film = video(id = "tt0111161")
        film.releaseWhenAway(1_000L)
        advanceTimeBy(60_000L)
        runCurrent()
        released(film, 0)
    }
}
