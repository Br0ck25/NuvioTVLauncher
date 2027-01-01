package com.nuvio.tv.mobile

import android.graphics.Bitmap
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.media.ImageReader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.nuvio.tv.DrawerItem
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.ui.components.LocalPageBehind
import com.nuvio.tv.ui.components.PageBehind
import com.nuvio.tv.ui.components.pageBehind
import com.nuvio.tv.ui.testing.TabletPill
import com.nuvio.tv.ui.theme.NuvioSkins
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.SkinPreview
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** With the Glass theme, what scrolls under the phone's bars is blurred, and never sharp where it can't be. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h924dp-port-xhdpi", application = android.app.Application::class)
class GlassBarBlurTest {
    @get:Rule(order = 1) val compose = createComposeRule()
    @get:Rule(order = 0) val touch = TabletPill(byFinger = true)
    private val live = MobileMode.blursLive

    @Before fun screen() = touch.touch()

    @After fun back() { MobileMode.blursLive = live }

    /** How far apart the lightest and darkest stripe are, seen through the edge of the bar: 255 is black beside white. */
    private fun contrast(name: String, skin: AppSkin = AppSkin.GLASS): Int {
        val behind = PageBehind()
        compose.setContent {
            NuvioTheme {
                SkinPreview(skin, NuvioSkins.spec(skin)) {
                    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background).testTag("page")) {
                        Row(Modifier.fillMaxSize().pageBehind(behind)) {
                            repeat(60) { Box(Modifier.fillMaxHeight().width(8.dp).background(if (it % 2 == 0) Color.White else Color.Black)) }
                        }
                        CompositionLocalProvider(LocalPageBehind provides behind, LocalBarLook provides remember { BarLook(BarStyle.EXPANDED) }) {
                            Column(Modifier.align(Alignment.BottomCenter)) {
                                OnTvBar(PhoneTvState(), {}, {})
                                MobileBottomBar(listOf(DrawerItem("home", "Home", icon = Icons.Default.Home)), "home", false, {}, {}, Modifier.testTag("bar"))
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val shot = hardwarePicture()
        System.getenv("MENU_SHOTS")?.let { folder -> File(folder, "glass bar $name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        // Just inside the top edge of the menu bar, clear of its buttons.
        val y = with(compose.density) { (compose.onNodeWithTag("bar").getUnclippedBoundsInRoot().top + 2.dp).roundToPx() }
        val line = (shot.width / 3..shot.width * 2 / 3).map { shot.getPixel(it, y) ushr 8 and 0xFF }
        return line.max() - line.min()
    }

    @Test fun `the page is blurred under it`() = contrast("live").let { assertTrue("$it", it < 12) }

    @Test fun `and hardly shows where it can't be`() {
        MobileMode.blursLive = false
        contrast("still").let { assertTrue("$it", it < 25) }
    }

    /** The page as a graphics chip draws it: a plain canvas leaves blurs out. */
    private fun hardwarePicture(): Bitmap {
        val view = (compose.onNode(isRoot()).fetchSemanticsNode().root as ViewRootForTest).view
        return compose.runOnUiThread {
            val node = RenderNode("page").apply {
                setPosition(0, 0, view.width, view.height)
                view.draw(beginRecording())
                endRecording()
            }
            ImageReader.newInstance(view.width, view.height, PixelFormat.RGBA_8888, 1).use { reader ->
                val renderer = HardwareRenderer().apply { setSurface(reader.surface); setContentRoot(node) }
                renderer.createRenderRequest().syncAndDraw()
                reader.acquireNextImage().use { image ->
                    val plane = image.planes[0]
                    val wide = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, view.height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(plane.buffer) }
                    renderer.destroy()
                    Bitmap.createBitmap(wide, 0, 0, view.width, view.height)
                }
            }
        }
    }
}
