package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.SkinPiece
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.testing.EveryScreen
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.testing.assertTapsFit
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.mobile.LocalMobileInnerPages
import com.nuvio.tv.mobile.MobileInnerPages
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import org.robolectric.annotation.Config
import io.mockk.verify

/** Settings > Themes & Look on every screen. */
class ThemesAndLookPageTest : EveryScreen("themes and look") {
    private val harness = SettingsScreenHarness()

    @Composable override fun Page() = harness.Provide { Box(Modifier.padding(24.dp)) { ThemeSettingsContent() } }

    @Test @Config(qualifiers = "de-${Screens.TV}") fun `nothing is cut off with German's long words`() {
        asTelevision()
        compose.setContent { NuvioTheme { Page() } }
        fun settle() { compose.mainClock.advanceTimeBy(800); compose.waitForIdle() }
        settle()
        compose.picture("german themes")
        compose.assertNothingCutOff { settle() }
        compose.picture("german themes end")
    }

    /** Down goes by the theme and the accent color in use, also after the colors were looked through, then to the first tile. */
    @Test @Config(qualifiers = Screens.TV) fun `down lands on what is in use and then on the sidebar`() {
        asTelevision()
        compose.setContent { NuvioTheme { Page() } }
        fun settle() = repeat(4) { compose.mainClock.advanceTimeBy(300); compose.waitForIdle() }
        fun press(key: Key) { compose.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }; settle() }
        settle()
        press(Key.DirectionDown) // From the themes or Add a Theme, whichever came first
        var tries = 0
        while (tries++ < 4 && compose.onAllNodes(isFocused() and hasContentDescription("Ocean")).fetchSemanticsNodes().isEmpty()) press(Key.DirectionDown)
        compose.onNode(isFocused()).assertContentDescriptionContains("Ocean")
        repeat(9) { press(Key.DirectionRight) }
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assertContentDescriptionContains("Ocean")
        compose.picture("themes color in use")
        tries = 0
        while (tries++ < 4 && compose.onAllNodes(isFocused() and hasText("AMOLED Black")).fetchSemanticsNodes().isEmpty()) press(Key.DirectionDown)
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assertTextContains("Sidebar")
        press(Key.DirectionDown)
        press(Key.DirectionUp)
        compose.onNode(isFocused()).assertTextContains("Sidebar")
    }
}

/** One piece of Themes & Look on every screen, and all of them on a TV and a phone. */
@Config(application = SettingsTestApp::class)
class LookPiecePageTest : EveryScreen("look piece home") {
    private var harness = SettingsScreenHarness(phoneSameAsTv = false)
    private var piece by mutableStateOf(LookPiece.HOME)

    @Composable override fun Page() = harness.Provide { key(piece) { LookPieceScreen(piece.name, "") {} } }

    private fun settle() { compose.mainClock.advanceTimeBy(800); compose.waitForIdle() }

    /** Each piece, seen as it opens and at its end. */
    private fun each(screen: String, upright: Boolean, check: () -> Unit) {
        compose.setContent { NuvioTheme { Page() } }
        val wrong = LookPiece.shown(upright, essential = false).mapNotNull {
            runCatching {
                piece = it
                settle()
                compose.picture("$screen ${it.name}")
                check()
                compose.picture("$screen ${it.name} end")
            }.exceptionOrNull()?.let { e -> "${it.name}: ${e.message}" }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    private fun onTv(screen: String) {
        asTelevision()
        each(screen, upright = false) { compose.assertNothingCutOff { settle() } }
    }

    @Test fun `no piece has anything cut off on a TV`() = onTv("tv")

    @Test @Config(qualifiers = "de-${Screens.TV}") fun `nor with German's long words`() = onTv("german")

    /** Picking a sidebar draws the page anew: the highlight stays on it, and the preview shows it even where it is hidden. */
    @Test @Config(qualifiers = Screens.TV) fun `the sidebar just picked keeps the highlight`() {
        asTelevision()
        piece = LookPiece.SIDEBAR
        var picked by mutableStateOf<Boolean?>(null)
        compose.setContent { NuvioTheme { key(picked) {
            remember { SettingsScreenHarness(phoneSameAsTv = false, modernSidebar = picked == true, sidebarHidden = true, pickedSidebar = picked) }.Provide { LookPieceScreen(piece.name, "") {} }
        } } }
        listOf(null, false, true).forEach {
            picked = it
            settle()
            compose.picture("sidebar picked $it")
            if (it != null) compose.onNode(isFocused()).assertContentDescriptionContains(if (it) "Modern" else "Classic")
        }
    }

    @Test @Config(qualifiers = Screens.PHONE) fun `every piece can be tapped on a phone`() {
        MobileMode.touchscreen = true
        each("phone", upright = true) { compose.assertTapsFit() }
    }

    /** As the app opens them on a phone, each with a Back button. */
    @Test @Config(qualifiers = Screens.PHONE) fun `on a phone Back stands beside the title`() {
        MobileMode.touchscreen = true
        val pages = MobileInnerPages().apply { wanted = true }
        compose.setContent { NuvioTheme { CompositionLocalProvider(LocalMobileInnerPages provides pages) { Page() } } }
        val wrong = LookPiece.shown(true, essential = false).mapNotNull {
            piece = it
            settle()
            compose.picture("phone back ${it.name}")
            val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
            val title = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).onFirst().fetchSemanticsNode().boundsInRoot
            "${it.name}: $back $title".takeIf { _ -> abs(back.center.y - title.center.y) > 2f || title.left < back.right || pages.titles != 1 }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    private fun ownThemes() {
        harness = SettingsScreenHarness(
            phoneSameAsTv = false, modernSidebar = true, ownSkins = mapOf(SkinPiece.SIDEBAR to AppSkin.MATERIAL, SkinPiece.QUICK_SETTINGS to AppSkin.GLASS, SkinPiece.MENU_BAR to AppSkin.MATERIAL)
        )
    }

    @Test fun `each with a theme of its own on a TV`() { ownThemes(); onTv("own") }

    @Test @Config(qualifiers = Screens.PHONE) fun `and on a phone`() {
        ownThemes()
        MobileMode.touchscreen = true
        each("own phone", upright = true) { compose.assertTapsFit() }
    }

    /** Right steps the sidebar's theme, on the row itself. */
    @Test @Config(qualifiers = Screens.TV) fun `the remote picks a theme for the sidebar`() {
        asTelevision()
        harness = SettingsScreenHarness(modernSidebar = true)
        piece = LookPiece.SIDEBAR
        compose.setContent { NuvioTheme { Page() } }
        settle()
        fun press(key: Key) { compose.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }; settle() }
        press(Key.DirectionDown)
        compose.picture("sidebar theme lit")
        compose.onNode(isFocused()).assertTextContains("Same as Main Theme", substring = true)
        compose.onNodeWithText("Hide Pill").assertExists()
        press(Key.DirectionRight)
        verify { harness.themes.onEvent(ThemeSettingsEvent.SelectOwnSkin(SkinPiece.SIDEBAR, AppSkin.CLASSIC)) }
        compose.assertNothingCutOff { settle() }
    }
}
