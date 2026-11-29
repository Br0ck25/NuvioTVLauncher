package com.nuvio.tv.core.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build

/**
 * Launcher: artwork for the square app tile shapes (rounded square, circle, square), the way Projectivy draws them:
 * the icon fills the whole shape, with no card colour showing around it.
 *  - An adaptive icon is drawn full-bleed (its background layer and foreground, without the system's own mask),
 *    so the tile shape is the only mask.
 *  - Any other icon whose corners are solid already fills the shape and is used as it is.
 *  - An icon with transparent corners (a logo or glyph) is centred on a dark backdrop taken from its own colours.
 * Fork file; InstalledAppsRepository.image() calls it, and only for the square shapes.
 */
object AppTileArt {
    private const val SIZE = 192

    /** [source] as tile art. Always a square bitmap. */
    fun prepare(source: Bitmap): Bitmap {
        val square = centreSquare(source)
        if (cornersSolid(square)) return Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(backdropFor(square))
        val inset = SIZE * 0.17f
        canvas.drawBitmap(square, null, RectF(inset, inset, SIZE - inset, SIZE - inset), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    /** An adaptive icon drawn full-bleed, or null for any other kind of icon. */
    fun fullBleed(drawable: Drawable): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || drawable !is AdaptiveIconDrawable) return null
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        // The layers are 108dp and only the middle 72dp shows: draw them 1.5x the tile, centred.
        val off = (SIZE * 0.25f).toInt()
        listOfNotNull(drawable.background, drawable.foreground).forEach { layer ->
            layer.setBounds(-off, -off, SIZE + off, SIZE + off)
            layer.draw(canvas)
        }
        return out
    }

    private fun centreSquare(b: Bitmap): Bitmap {
        if (b.width == b.height) return b
        val side = minOf(b.width, b.height)
        return Bitmap.createBitmap(b, (b.width - side) / 2, (b.height - side) / 2, side, side)
    }

    /** True when the four corners are (almost) opaque, so the icon already fills its square. */
    private fun cornersSolid(b: Bitmap): Boolean {
        val m = (b.width * 0.03f).toInt().coerceAtLeast(1)
        val points = listOf(m to m, (b.width - 1 - m) to m, m to (b.height - 1 - m), (b.width - 1 - m) to (b.height - 1 - m))
        return points.all { (x, y) -> Color.alpha(b.getPixel(x, y)) >= 230 }
    }

    /** A dark colour from the icon's own: the average of its visible pixels, darkened and calmed. */
    private fun backdropFor(b: Bitmap): Int {
        var r = 0L; var g = 0L; var bl = 0L; var n = 0L
        val step = (b.width / 24).coerceAtLeast(1)
        var y = 0
        while (y < b.height) {
            var x = 0
            while (x < b.width) {
                val p = b.getPixel(x, y)
                if (Color.alpha(p) > 128) {
                    r += Color.red(p); g += Color.green(p); bl += Color.blue(p); n++
                }
                x += step
            }
            y += step
        }
        if (n == 0L) return Color.rgb(40, 40, 46)
        val hsv = FloatArray(3)
        Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (bl / n).toInt(), hsv)
        hsv[1] = minOf(hsv[1], 0.55f)
        hsv[2] = minOf(hsv[2], 0.32f).coerceAtLeast(0.18f)
        return Color.HSVToColor(hsv)
    }
}
