package com.nuvio.tv.ui.screens.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class HomeMixMenuTest {
    @get:Rule val compose = createComposeRule()

    private fun settle() = repeat(6) { compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }
    private fun press(key: Key) { compose.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }; settle() }

    @Test
    fun `a held channel goes in Live TV and the menu stays open`() {
        var target by mutableStateOf(HomeMixTarget.Saved("m", "Friends Channel"))
        compose.setContent {
            NuvioTheme {
                HomeMixMenu(target, onDismiss = {}, onOpen = {}, onLiveTv = { saved, on -> target = saved.copy(liveTv = on) }, onRemove = {}, onHide = {})
            }
        }
        settle()
        compose.onNodeWithText("Open Channel").assertIsFocused()
        press(Key.DirectionDown)
        compose.onNodeWithText("Show in Live TV").assertIsFocused()
        compose.onNodeWithText("Off").assertExists()
        press(Key.DirectionCenter)
        assertTrue(target.liveTv)
        compose.onNodeWithText("On").assertExists()
        compose.onNodeWithText("Show in Live TV").assertIsFocused()
        compose.assertNothingCutOff { settle() }
    }
}
