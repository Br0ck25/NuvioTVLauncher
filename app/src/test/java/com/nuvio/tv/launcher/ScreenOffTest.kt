package com.nuvio.tv.launcher

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Screen Off: black until a button, and the volume still works. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = Application::class)
class ScreenOffTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @After fun end() = ScreenOff.end()

    private fun press(key: Key, down: Boolean) {
        compose.onNode(isFocused()).performKeyInput { if (down) keyDown(key) else keyUp(key) }
        compose.waitForIdle()
    }

    @Test fun `any button brings the picture back once it is let go, the volume doesn't`() {
        compose.setContent { NuvioTheme { ScreenOffCover() } }
        val hint = compose.activity.getString(R.string.screen_off_hint)
        compose.onNodeWithText(hint).assertDoesNotExist()
        compose.runOnUiThread { ScreenOff.start() }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        for (key in listOf(Key.VolumeUp, Key.VolumeDown)) { press(key, true); press(key, false) }
        assertTrue(ScreenOff.on.value)
        press(Key.DirectionLeft, true)
        assertTrue("still pressed", ScreenOff.on.value)
        press(Key.DirectionLeft, false)
        assertFalse(ScreenOff.on.value)
        compose.onNodeWithText(hint).assertDoesNotExist()
    }
}
