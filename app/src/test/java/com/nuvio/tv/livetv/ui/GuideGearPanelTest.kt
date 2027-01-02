package com.nuvio.tv.livetv.ui

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNoTextCut
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE = "w360dp-h740dp-port-xhdpi"

/** The guide's display panel: the names of its switches are whole. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class GuideGearPanelTest {
    @get:Rule val compose = createComposeRule()

    private fun check(name: String) {
        compose.setContent { NuvioTheme { GuideGearPanel(LiveTvSettings(), onChange = {}, filtersActive = false, onFilters = {}, onSettings = {}, onDismiss = {}) } }
        compose.waitForIdle()
        compose.picture("guide gear $name")
        compose.assertNoTextCut()
    }

    @Test @Config(qualifiers = PHONE) fun `its X closes it, beside the heading`() {
        var closed = 0
        compose.setContent { NuvioTheme { GuideGearPanel(LiveTvSettings(), onChange = {}, filtersActive = false, onFilters = {}, onSettings = {}, onDismiss = { closed++ }) } }
        val x = compose.onNodeWithContentDescription("Close")
        val heading = compose.onNodeWithText("Guide Display").getUnclippedBoundsInRoot()
        val at = x.getUnclippedBoundsInRoot()
        assertTrue("$at beside $heading", at.left >= heading.right && at.top < heading.bottom && at.bottom > heading.top)
        x.performClick()
        assertEquals(1, closed)
    }

    @Test @Config(qualifiers = PHONE) fun `on a phone`() = check("phone")

    @Test @Config(qualifiers = "de-$PHONE") fun `on a phone in German`() = check("phone de")

    @Test @Config(qualifiers = "el-$PHONE") fun `on a phone in Greek`() = check("phone el")

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV`() {
        asTelevision()
        check("tv")
    }
}
