package com.nuvio.tv.launcher

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppIconOption
import com.nuvio.tv.ui.screens.settings.iconResource
import java.io.File
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The app's icons as Android draws them: every colour its own, whole in a round icon, and with the one-colour form phones tint. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppIconArtTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val side = 432 // The 108 dp of an adaptive icon; a phone shows the middle 72 dp at most

    private fun draw(paint: (Canvas) -> Unit) = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { paint(Canvas(it)) }

    private fun save(name: String, shot: Bitmap) {
        System.getenv("MENU_SHOTS")?.let { folder -> File(folder, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 90, it) } }
    }

    @Test fun `no phone's icon shape cuts the symbol`() {
        val backdrops = AppIconOption.entries.map { option ->
            val icon = context.getDrawable(option.iconResource) as AdaptiveIconDrawable
            val layers = listOf(icon.background, icon.foreground, icon.monochrome)
            layers.forEach { assertNotNull("$option", it); it!!.setBounds(0, 0, side, side) }
            save("icon $option", draw { icon.background.draw(it); icon.foreground.draw(it) })
            listOf(icon.foreground, icon.monochrome!!).forEach { layer ->
                val shot = draw(layer::draw)
                val reach = (0 until side).maxOf { y ->
                    (0 until side).filter { x -> Color.alpha(shot.getPixel(x, y)) > 128 }.maxOfOrNull { x -> hypot(x - side / 2f, y - side / 2f) } ?: 0f
                }
                assertTrue("$option reaches $reach", reach in 90f..(36f * 4)) // 36 dp: the largest circle every phone shows
            }
            draw(icon.background::draw).getPixel(side / 4, side / 4)
        }
        assertEquals("every colour has its own background", backdrops.size, backdrops.distinct().size)
    }

    @Test fun `the notification icon is one flat shape`() {
        val icon = context.getDrawable(R.drawable.ic_notification)!!.apply { setBounds(0, 0, side, side) }
        val shot = draw(icon::draw)
        save("icon notification", draw { it.drawColor(Color.DKGRAY); icon.draw(it) })
        val solid = (0 until side step 3).flatMap { y -> (0 until side step 3).map { x -> shot.getPixel(x, y) } }.filter { Color.alpha(it) == 255 }
        assertTrue(solid.size in 3000..12000) // Not a filled square
        assertTrue(solid.all { it == Color.WHITE })
    }
}
