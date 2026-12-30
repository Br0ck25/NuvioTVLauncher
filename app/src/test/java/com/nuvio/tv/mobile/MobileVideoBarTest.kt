package com.nuvio.tv.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.screens.home.HomeProfile
import com.nuvio.tv.ui.screens.home.LocalHomeProfile
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.youtube.NuTubeShrink
import com.nuvio.tv.youtube.NuTubeUpright
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The menu bar under an upright video, the pages that run on under a floating one, and Home's top line. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h924dp-port-xhdpi", application = android.app.Application::class)
class MobileVideoBarTest {
    @get:Rule val compose = createComposeRule()

    @After fun clear() { NuTubeShrink.onBack = null; NuTubeUpright.sideways = null; MobileVideoBar.arrived() }

    @Test fun `a button sends the video to the window, then opens its page`() {
        val done = mutableListOf<String>()
        NuTubeShrink.onBack = { asked -> done += "window $asked"; true }
        MobileVideoBar.leave({ done += "closed" }) { done += "page" }
        assertEquals(listOf("window true"), done)
        MobileVideoBar.arrived()
        MobileVideoBar.arrived()
        assertEquals(listOf("window true", "page"), done)
    }

    @Test fun `without the window the video closes`() {
        val done = mutableListOf<String>()
        NuTubeShrink.onBack = { false }
        MobileVideoBar.leave({ done += "closed" }) { done += "page" }
        MobileVideoBar.arrived()
        assertEquals(listOf("closed", "page"), done)
    }

    @Test fun `the bar goes while a sheet is open or the page under the video has no room`() {
        var sheet by mutableStateOf(false)
        var room by mutableStateOf(300.dp)
        compose.setContent { NuvioTheme { CompositionLocalProvider(LocalMobileBarRoom provides MobileBarRoom(80.dp)) {
            Box(Modifier.height(room)) { OverMobileVideoBar { Box(Modifier.fillMaxSize().testTag("page")) } }
            if (sheet) NoMobileVideoBar()
        } } }
        compose.waitForIdle()
        assertTrue(MobileVideoBar.shown)
        assertEquals("clear of the bar", 220f, compose.onNodeWithTag("page").getUnclippedBoundsInRoot().run { bottom - top }.value, 1f)
        compose.runOnIdle { sheet = true }
        compose.waitForIdle()
        assertFalse(MobileVideoBar.shown)
        compose.runOnIdle { sheet = false; room = 0.dp }
        compose.waitForIdle()
        assertFalse(MobileVideoBar.shown)
    }

    @Test fun `what stands at a page's foot stays over the bar, and the last row ends above it`() {
        var pressed = 0
        val lift = BarLift(160f) // 80 dp
        compose.setContent { NuvioTheme { CompositionLocalProvider(LocalBarLift provides lift) {
            Column(Modifier.liftsOverBar(BarLook(BarStyle.EXPANDED), 160f, lift)) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("list")) { items(20) { Text("Row $it", Modifier.fillMaxWidth().height(100.dp)) } }
                Box(Modifier.footOverBar().fillMaxWidth().height(60.dp).testTag("player").clickable { pressed++ })
            }
        } } }
        fun player() = compose.onNodeWithTag("player").getUnclippedBoundsInRoot()
        val page = compose.onNodeWithTag("list").getUnclippedBoundsInRoot()
        assertEquals("the list runs on behind both", 924f, page.bottom.value, 1f)
        assertEquals(924f - 80f, player().bottom.value, 1f)
        repeat(4) { compose.onNodeWithTag("list").performTouchInput { swipe(center, center.copy(y = 10f), 150) }; compose.waitForIdle() }
        assertEquals("in its place", 924f - 80f, player().bottom.value, 1f)
        assertEquals(player().top.value, compose.onNodeWithText("Row 19").getUnclippedBoundsInRoot().bottom.value, 1f)
        compose.onNodeWithTag("player").performClick()
        assertEquals(1, pressed)
    }

    @Test fun `every page runs on under a floating bar but those to type in at the foot`() {
        listOf("home", "youtube", "music", "live_tv", "settings", "sports", "apps", "detail/{itemId}").forEach { assertTrue(it, runsUnderBar(it)) }
        listOf("discover_ask", "watch_party?code={code}").forEach { assertFalse(it, runsUnderBar(it)) }
    }

    @Test fun `Home's line has your picture and the settings`() {
        val pressed = mutableListOf<String>()
        compose.setContent { NuvioTheme { CompositionLocalProvider(LocalHomeProfile provides HomeProfile("Sam", "#1E88E5", null) { pressed += "profiles" }) {
            MobileHomeTop({ pressed += "settings" })
        } } }
        compose.onNodeWithText("Nuvio Launcher", substring = true).assertExists()
        compose.onNodeWithText("S").performClick()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("profiles", "settings"), pressed)
    }
}
