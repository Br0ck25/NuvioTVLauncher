package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.testing.EveryScreen
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.testing.assertTapsFit
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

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
}

/** One piece of Themes & Look on every screen, and all of them on a TV and a phone. */
@Config(application = SettingsTestApp::class)
class LookPiecePageTest : EveryScreen("look piece home") {
    private val harness = SettingsScreenHarness(phoneSameAsTv = false)
    private var piece by mutableStateOf(LookPiece.HOME)

    @Composable override fun Page() = harness.Provide { key(piece) { LookPieceScreen(piece.name, "") {} } }

    private fun settle() { compose.mainClock.advanceTimeBy(800); compose.waitForIdle() }

    /** Each piece, seen as it opens and at its end. */
    private fun each(screen: String, upright: Boolean, check: () -> Unit) {
        compose.setContent { NuvioTheme { Page() } }
        val wrong = (LookPiece.shown(upright, essential = false) + listOfNotNull(LookPiece.PHONE.takeIf { !upright })).mapNotNull {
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

    @Test @Config(qualifiers = Screens.PHONE) fun `every piece can be tapped on a phone`() {
        MobileMode.touchscreen = true
        each("phone", upright = true) { compose.assertTapsFit() }
    }

    @Test @Config(qualifiers = Screens.TV) fun `the remote goes through the phones' theme`() {
        asTelevision()
        piece = LookPiece.PHONE
        compose.setContent { NuvioTheme { Page() } }
        settle()
        fun press(key: Key) { compose.onRoot().performKeyInput { pressKey(key) }; settle() }
        press(Key.DirectionDown); press(Key.DirectionRight)
        compose.picture("phone theme lit")
        compose.onNode(isFocused()).assertContentDescriptionContains("Glass")
        press(Key.DirectionDown)
        compose.picture("phone color lit")
        press(Key.DirectionDown)
        compose.picture("phone black lit")
        compose.onNode(isFocused()).assertTextContains("Black Background")
    }
}
