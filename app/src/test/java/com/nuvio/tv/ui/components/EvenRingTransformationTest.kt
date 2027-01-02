package com.nuvio.tv.ui.components

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.allowHardware
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.theme.NuvioTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A profile picture's own white ring is the same width all the way round, and other pictures are left alone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EvenRingTransformationTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val side = 144

    /** A pink disc in a white ring, [dx] and [dy] off centre, with a white shirt that runs into the ring. */
    private fun picture(dx: Float, dy: Float, width: Int = side): Bitmap = Bitmap.createBitmap(width, side, Bitmap.Config.ARGB_8888).also {
        val canvas = Canvas(it)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(214, 104, 205) }
        canvas.drawCircle(width / 2f + dx, side / 2f + dy, 64f, paint)
        canvas.drawRect(width / 2f - 12, side * 0.75f, width / 2f + 12, side.toFloat(), paint.apply { color = Color.WHITE })
    }

    /** How wide the ring is at the top, left and right. */
    private fun ring(shot: Bitmap): List<Int> {
        fun white(x: Int, y: Int) = Color.green(shot.getPixel(x, y)) > 180
        val (cx, cy) = shot.width / 2 to shot.height / 2
        val edge = (shot.width - side) / 2
        return listOf((0 until side).first { !white(cx, it) }, (0 until side).first { !white(edge + it, cy) }, (0 until side).first { !white(edge + side - 1 - it, cy) })
    }

    @Test fun `an off-centre ring becomes even`() {
        for ((dx, dy) in listOf(0f to -3f, 2f to -2f, -3f to 1f)) {
            val before = picture(dx, dy)
            val after = EvenRingTransformation.evened(before)
            System.getenv("MENU_SHOTS")?.let { File(it, "ring $dx $dy.png").outputStream().use { out -> after.compress(Bitmap.CompressFormat.PNG, 100, out) } }
            assertTrue("before ${ring(before)}", ring(before).let { it.max() - it.min() } >= 2)
            assertTrue("after ${ring(after)}", ring(after).let { it.max() - it.min() } <= 1)
        }
    }

    @Test fun `a picture wider than it is tall too`() {
        val after = ring(EvenRingTransformation.evened(picture(3f, 0f, width = 200)))
        assertTrue("$after", after.max() - after.min() <= 1)
    }

    @Test fun `in a round button it is even, highlighted or not`() {
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).allowHardware(false).coroutineContext(Dispatchers.Main.immediate).build())
        val file = File.createTempFile("face", ".png").apply { outputStream().use { Bitmap.createScaledBitmap(picture(1.5f, -3f), 512, 512, true).compress(Bitmap.CompressFormat.PNG, 100, it) } }
        compose.setContent {
            NuvioTheme {
                Box(Modifier.size(300.dp, 80.dp).background(ComposeColor(0xFF12506E))) {
                    for (at in 0..1) Box(Modifier.offset(20.dp + 60.dp * at, 20.dp)) {
                        NuvioOverlayButton({}, Modifier.width(NUVIO_OVERLAY_HEIGHT).testTag("$at"), CircleShape, bold = true) {
                            ProfileAvatarCircle("Sam", "#1E88E5", size = 36.dp, avatarImageUrl = file.toURI().toString(), imageCrossfade = false)
                        }
                    }
                    Box(Modifier.offset(170.dp, 5.dp)) { ProfileAvatarCircle("Sam", "#1E88E5", size = 70.dp, avatarImageUrl = file.toURI().toString(), imageCrossfade = false) }
                }
            }
        }
        compose.onNodeWithTag("1").requestFocus()
        repeat(6) { Thread.sleep(100); compose.waitForIdle() }
        val view = (compose.onNode(isRoot()).fetchSemanticsNode().root as ViewRootForTest).view
        val shot = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        System.getenv("MENU_SHOTS")?.let { File(it, "round buttons.png").outputStream().use { out -> shot.compress(Bitmap.CompressFormat.PNG, 100, out) } }
        for (centre in listOf(38, 98)) { // From the disc's middle: as far to its edge at the top, left and right
            val px = view.resources.displayMetrics.density
            fun out(dx: Int, dy: Int) = generateSequence(0) { it + 1 }.first { val p = shot.getPixel((centre * px).toInt() + dx * it, (38 * px).toInt() + dy * it); Color.red(p) < 190 || Color.green(p) > 170 }
            val far = listOf(out(0, -1), out(-1, 0), out(1, 0))
            assertTrue("$far", far.min() > 20 && far.max() - far.min() <= 1)
        }
    }

    @Test fun `pictures without such a ring stay as they are`() {
        val even = picture(0f, 0f)
        assertSame(even, EvenRingTransformation.evened(even))
        val plain = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        assertSame(plain, EvenRingTransformation.evened(plain))
        val photo = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        for (x in 0 until side) for (y in 0 until side) photo.setPixel(x, y, Color.rgb(x, y, 120))
        assertSame(photo, EvenRingTransformation.evened(photo))
    }
}
