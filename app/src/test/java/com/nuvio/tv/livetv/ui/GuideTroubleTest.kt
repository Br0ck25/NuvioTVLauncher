package com.nuvio.tv.livetv.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.livetv.model.PlaylistSource
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.testing.assertTapsFit
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The guide without channels says why they didn't load, and only then offers its menu. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GuideTroubleTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val refused = "HTTP 458: the provider refused this login for now (too many connections, expired, or blocked). Close other apps using it and try again later."

    private fun playlist(id: String, error: String?) = PlaylistSource(id, "List $id", "http://provider.test/$id", lastError = error)

    @After fun tearDown() { MobileMode.touchscreen = false; MobileMode.phoneDevice = false }

    @Test fun `each failed playlist gives its reason in plain words`() {
        val plain = "The provider refused this login for now (too many connections, expired, or blocked). Close other apps using it and try again later."
        assertEquals(listOf(plain), guideTroubleReasons(context, listOf(playlist("a", refused))))
        assertEquals(
            listOf("List a: $plain", "List b: Something went wrong."),
            guideTroubleReasons(context, listOf(playlist("a", refused), playlist("b", "java.lang.NullPointerException"), playlist("c", null)))
        )
        assertEquals(listOf("The provider's server didn't respond, try again later"),
            guideTroubleReasons(context, listOf(playlist("a", "HTTP 503: the provider's server didn't respond, try again later"))))
        assertEquals(emptyList<String>(), guideTroubleReasons(context, listOf(playlist("a", null), playlist("b", refused).copy(sportsOnly = true))))
    }

    @Test fun `the guide names the reasons and the VPN, all of it readable`() {
        val trouble = GuideTrouble(listOf("List a: $refused", "List b: Something went wrong."), vpnInTheWay = true)
        compose.setContent { NuvioTheme { trouble.NothingHere() } }
        compose.onNodeWithText("Your Channels Couldn't Be Loaded").assertIsDisplayed()
        compose.onNodeWithText("too many connections", substring = true).assertIsDisplayed()
        compose.onNodeWithText("some providers block VPNs", substring = true).assertIsDisplayed()
        assertTrue(trouble.open() && trouble.menuOpen)
    }

    @Test fun `an empty group is only an empty group`() {
        val trouble = GuideTrouble(emptyList(), vpnInTheWay = false)
        compose.setContent { NuvioTheme { trouble.NothingHere() } }
        compose.onNodeWithText("No channels in this group").assertIsDisplayed()
        assertFalse(trouble.open() || trouble.menuOpen)
    }

    @Test @Config(qualifiers = "w360dp-h740dp-port-xxhdpi") fun `a phone has a button for the menu`() {
        MobileMode.touchscreen = true
        MobileMode.phoneDevice = true
        val trouble = GuideTrouble(listOf(refused), vpnInTheWay = true)
        compose.setContent { NuvioTheme { trouble.NothingHere() } }
        compose.assertTapsFit()
        compose.onNodeWithText("Options").performClick()
        assertTrue(trouble.menuOpen)
    }
}
