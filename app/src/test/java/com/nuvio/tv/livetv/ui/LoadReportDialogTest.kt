package com.nuvio.tv.livetv.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvLoadReport
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The report's window: a long report leaves its buttons their full height. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = LayoutTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LoadReportDialogTest {
    @get:Rule val compose = createComposeRule()

    @Before fun fill() {
        LiveTvLoadReport.lines.value = List(80) { "+$it.5s  Guide update: playlist downloads and channel preparation took $it ms" }
        LiveTvLoadReport.settingsSource = { List(3) { "Playlists: \"A playlist with a long name\": on, live on, movies & series on" } }
    }

    @After fun clear() {
        MobileMode.phoneDevice = false
        LiveTvLoadReport.lines.value = emptyList()
        LiveTvLoadReport.settingsSource = null
    }

    private fun check(vararg buttons: Int) {
        compose.setContent { NuvioTheme { LoadReportDialog {} } }
        repeat(10) { compose.mainClock.advanceTimeBy(100); Thread.sleep(20); compose.waitForIdle() }
        buttons.forEach { id ->
            compose.onNode(hasText(RuntimeEnvironment.getApplication().getString(id)) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(40.dp)
        }
    }

    private val phoneButtons = intArrayOf(R.string.send_report_share, R.string.iptv_settings_support_capture_start, R.string.action_close)

    @Test
    @Config(qualifiers = "w411dp-h731dp-port-xhdpi")
    fun `on a phone`() { MobileMode.phoneDevice = true; check(*phoneButtons) }

    @Test
    @Config(qualifiers = "w360dp-h640dp-port-xhdpi")
    fun `on a small phone`() { MobileMode.phoneDevice = true; check(*phoneButtons) }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi")
    fun `on a TV`() = check(R.string.iptv_settings_support_capture_start, R.string.action_close)
}
