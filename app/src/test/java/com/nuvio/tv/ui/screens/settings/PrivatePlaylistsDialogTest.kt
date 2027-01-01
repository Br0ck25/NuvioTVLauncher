package com.nuvio.tv.ui.screens.settings

import androidx.compose.ui.test.junit4.createComposeRule
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNoTextCut
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE = "w360dp-h740dp-port-xhdpi"

/** The choice between shared playlists and a profile's own: its title and long button names are whole. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class PrivatePlaylistsDialogTest {
    @get:Rule val compose = createComposeRule()

    private fun check(name: String, own: Boolean = false) {
        compose.setContent { NuvioTheme { PrivatePlaylistsDialog(own, onChoose = { _, _ -> }, onDismiss = {}) } }
        compose.waitForIdle()
        compose.picture("own playlists $name")
        compose.assertNoTextCut()
    }

    @Test @Config(qualifiers = PHONE) fun `on a phone`() = check("phone")

    @Test @Config(qualifiers = PHONE) fun `back to shared on a phone`() = check("phone shared", own = true)

    @Test @Config(qualifiers = "it-$PHONE") fun `on a phone in Italian`() = check("phone it")

    @Test @Config(qualifiers = "el-$PHONE") fun `on a phone in Greek`() = check("phone el")

    @Test @Config(qualifiers = "sq-$PHONE") fun `on a phone in Albanian`() = check("phone sq")

    @Test @Config(qualifiers = "ta-$PHONE") fun `on a phone in Tamil`() = check("phone ta")

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV`() {
        asTelevision()
        check("tv")
        compose.assertNothingCutOff { compose.waitForIdle() }
    }
}
