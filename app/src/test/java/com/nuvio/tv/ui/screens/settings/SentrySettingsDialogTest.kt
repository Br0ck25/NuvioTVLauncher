package com.nuvio.tv.ui.screens.settings

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.data.local.SentrySettingsDataStore
import com.nuvio.tv.livetv.crash.CrashCatcher
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNoTextCut
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class SentrySettingsDialogTest {
    @get:Rule val compose = createComposeRule()
    private val answers = ArrayList<Boolean>()

    private fun show(afterCrash: Boolean) {
        compose.setContent { NuvioTheme { SentrySettingsDialog(afterCrash, answers::add) } }
        compose.waitForIdle()
        compose.assertNoTextCut()
    }

    @Test @Config(qualifiers = "w360dp-h740dp-port-xhdpi") fun `on a phone, Turn On says yes`() {
        show(afterCrash = true)
        compose.onNodeWithText("Turn On", useUnmergedTree = true).performClick()
        assertEquals(listOf(true), answers)
    }

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV, OK on the first button says no`() {
        asTelevision()
        show(afterCrash = true)
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
        assertEquals(listOf(false), answers)
    }

    @Test fun `off until someone answers, and an answer counts as one`() = runBlocking {
        val settings = SentrySettingsDataStore(ApplicationProvider.getApplicationContext())
        assertFalse(settings.isEnabled())
        assertFalse(settings.isAnswered())
        settings.setEnabled(false)
        assertTrue(settings.isAnswered())
        assertFalse(settings.isEnabled())
    }

    @Test fun `a crash is told once`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertFalse(CrashCatcher.takeCrashed(context))
        File(context.filesDir, "crashed_since_asked").createNewFile()
        assertTrue(CrashCatcher.takeCrashed(context))
        assertFalse(CrashCatcher.takeCrashed(context))
    }
}
