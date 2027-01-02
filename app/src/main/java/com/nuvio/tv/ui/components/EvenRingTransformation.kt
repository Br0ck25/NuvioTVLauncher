package com.nuvio.tv.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import coil3.size.Size
import coil3.transform.Transformation
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Many profile pictures have a white ring drawn into them, often not quite centred, so cut out round it is thicker on one
 * side. This finds such a ring and moves the picture so that the ring is the same width all the way round. Others stay as they are.
 */
internal object EvenRingTransformation : Transformation() {
    override val cacheKey = "evenRing"

    private const val ANGLES = 120
    private const val SAME_COLOR = 40 // Of the three channels together
    private const val THICKEST = 0.22f // Of the radius
    private const val FURTHEST_OFF = 0.08f

    override suspend fun transform(input: Bitmap, size: Size): Bitmap = evened(input)

    internal fun evened(input: Bitmap): Bitmap {
        val side = minOf(input.width, input.height)
        val left = (input.width - side) / 2
        val top = (input.height - side) / 2
        val inside = insideRing(IntArray(side * side).also { input.getPixels(it, 0, side, left, top, side, side) }, side) ?: return input
        val middle = side / 2f
        val off = hypot(inside.x - middle, inside.y - middle)
        if (off < 0.25f || off > middle * FURTHEST_OFF) return input
        // The widest circle around the inside's own middle that the picture still fills.
        val half = middle - off
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            scale(middle / half, middle / half)
            translate(half - inside.x - left, half - inside.y - top)
            drawBitmap(input, Rect(0, 0, input.width, input.height), RectF(0f, 0f, input.width.toFloat(), input.height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return out
    }

    private class Point(val x: Float, val y: Float)
    private class Circle(val x: Float, val y: Float, val radius: Float)

    /** The circle inside a ring of one colour along the picture's round edge, or null when there is no such ring. */
    private fun insideRing(pixels: IntArray, side: Int): Circle? {
        val middle = side / 2f
        fun at(angle: Int, radius: Float): Int {
            val turn = angle * 2.0 * Math.PI / ANGLES
            val x = (middle + radius * cos(turn)).toInt().coerceIn(0, side - 1)
            val y = (middle + radius * sin(turn)).toInt().coerceIn(0, side - 1)
            return pixels[y * side + x]
        }
        val rim = (0 until ANGLES).map { at(it, middle * 0.975f) }
        fun typical(channel: (Int) -> Int) = rim.map(channel).sorted()[ANGLES / 2]
        val ring = Color.rgb(typical(Color::red), typical(Color::green), typical(Color::blue))
        fun isRing(pixel: Int) = Color.alpha(pixel) > 250 &&
            abs(Color.red(pixel) - Color.red(ring)) + abs(Color.green(pixel) - Color.green(ring)) + abs(Color.blue(pixel) - Color.blue(ring)) < SAME_COLOR
        if (rim.count(::isRing) < ANGLES * 0.97f) return null

        // Where the ring ends, looking inwards. Where the picture goes on in the ring's colour (a white shirt), nothing is found.
        val step = 0.25f
        var edge = (0 until ANGLES).mapNotNull { angle ->
            var radius = middle * 0.975f
            while (radius > middle * (1f - THICKEST) && isRing(at(angle, radius))) radius -= step
            if (radius <= middle * (1f - THICKEST)) return@mapNotNull null
            val turn = angle * 2.0 * Math.PI / ANGLES
            Point((middle + radius * cos(turn)).toFloat(), (middle + radius * sin(turn)).toFloat())
        }
        repeat(2) {
            if (edge.size < ANGLES / 2) return null
            val circle = circleThrough(edge) ?: return null
            edge = edge.filter { abs(hypot(it.x - circle.x, it.y - circle.y) - circle.radius) < middle * 0.02f }
        }
        return if (edge.size < ANGLES / 2) null else circleThrough(edge)
    }

    /** The circle closest to all of [points] (least squares). */
    private fun circleThrough(points: List<Point>): Circle? {
        val mx = points.sumOf { it.x.toDouble() } / points.size
        val my = points.sumOf { it.y.toDouble() } / points.size
        var uu = 0.0; var vv = 0.0; var uv = 0.0; var uz = 0.0; var vz = 0.0
        for (point in points) {
            val u = point.x - mx
            val v = point.y - my
            val z = u * u + v * v
            uu += u * u; vv += v * v; uv += u * v; uz += u * z; vz += v * z
        }
        val scale = 2 * (uu * vv - uv * uv)
        if (abs(scale) < 1e-6) return null
        val x = (uz * vv - vz * uv) / scale
        val y = (vz * uu - uz * uv) / scale
        return Circle((x + mx).toFloat(), (y + my).toFloat(), kotlin.math.sqrt(x * x + y * y + (uu + vv) / points.size).toFloat())
    }
}
