package com.nuvio.tv.youtube

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import com.nuvio.tv.ui.theme.NuvioTheme
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The tick on a nuTube video you've watched. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = LayoutTestApp::class)
class NuTubeWatchedMarkTest {
    @get:Rule val compose = createComposeRule()

    private fun ticks(id: String, percent: Int, kind: YtKind = YtKind.VIDEO, live: Boolean = false): Int {
        val item = YtItem(
            kind = kind, videoId = id, title = "t", author = null, meta = null, thumbnail = null, badge = null, isLive = live,
            channelId = null, percentWatched = percent, source = mockk(relaxed = true)
        )
        compose.setContent { NuvioTheme { Box(Modifier.size(320.dp, 180.dp)) { CardMarks(item) } } }
        return compose.onAllNodesWithContentDescription("Watched").fetchSemanticsNodes().size
    }

    @Test
    fun `watched on YouTube`() = assertEquals(1, ticks("account", 100))

    @Test
    fun `watched to its last seconds on this device`() {
        YouTubeProgress.record(RuntimeEnvironment.getApplication(), YouTubeProgress.ID_PREFIX + "here", 595_000, 600_000)
        assertEquals(1, ticks("here", 0))
    }

    @Test
    fun `not when only started`() = assertEquals(0, ticks("started", 60))

    @Test
    fun `not on a live video`() = assertEquals(0, ticks("live", 100, live = true))

    @Test
    fun `not on a playlist`() = assertEquals(0, ticks("list", 100, YtKind.PLAYLIST))
}
