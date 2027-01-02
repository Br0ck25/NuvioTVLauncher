package com.nuvio.tv.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as Argb
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.ui.theme.NuvioSkins
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.SkinPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** A floating panel in the Glass theme opens with its glass already there. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class FrostedPanelTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** The color in the middle of the page. */
    private fun middle(): Int {
        val view = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        return bitmap.getPixel(view.width / 2, view.height / 2)
    }

    @Test fun `it is never seen without its glass`() {
        var open by mutableStateOf(false)
        compose.setContent {
            NuvioTheme {
                SkinPreview(AppSkin.GLASS, NuvioSkins.spec(AppSkin.GLASS)) {
                    Box(Modifier.fillMaxSize().background(Color.Red), Alignment.Center) { // theme-check: ok: a page to see through the glass
                        if (open) Box(Modifier.size(300.dp).skinPanel(RoundedCornerShape(20.dp)))
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        open = true
        val seen = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(10) // The copy is blurred on another thread
            ShadowLooper.idleMainLooper()
            middle()
        }.distinct()
        assertEquals("the page, then the glass: " + seen.map { Integer.toHexString(it) }, 2, seen.size)
        assertEquals(Argb.RED, seen[0])
        assertTrue("the page's red is in the glass", Argb.red(seen[1]) > Argb.blue(seen[1]) + 30)
    }
}
