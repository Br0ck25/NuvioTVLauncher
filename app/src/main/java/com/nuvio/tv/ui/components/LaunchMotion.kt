package com.nuvio.tv.ui.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.pow
import kotlin.math.roundToInt

/** What both ways of drawing the launch animation share around the logo: the glow behind it and the zoom it leaves with. */
internal object LaunchMotion {
    /** The logo grows toward the viewer and fades away in this time. */
    const val EXIT_MS = 320
    private const val BACKDROP_IN_MS = 470f

    /** The logo's size on its way out, [exit] going from 0 to 1. */
    fun exitScale(exit: Float): Float = 1f + 1.8f * exit.coerceIn(0f, 1f).pow(2.7f)

    /** How visible the logo still is on its way out. */
    fun exitLogoAlpha(exit: Float): Float = 1f - ((exit - 0.32f) / 0.68f).coerceIn(0f, 1f)

    /** How visible the splash as a whole still is: it goes a little later than the logo starts to. */
    fun exitAlpha(exit: Float): Float = 1f - ((exit - 0.42f) / 0.58f).coerceIn(0f, 1f)

    fun backdropAlpha(elapsedMs: Float): Float = (elapsedMs / BACKDROP_IN_MS).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) }
}

/** For a page's content while the launch animation is over it ([covered]): it waits out of sight, then floats in as the logo zooms away. */
@Composable
internal fun Modifier.arrivesAfterLaunch(covered: Boolean): Modifier {
    val arrival by animateFloatAsState(
        targetValue = if (covered) 0f else 1f,
        // Out as quickly as the splash comes in, in once most of the logo is gone.
        animationSpec = if (covered) tween(200) else tween(240, delayMillis = 260, easing = LinearOutSlowInEasing),
        label = "arrivesAfterLaunch" // theme-check: ok: animation debug label
    )
    return graphicsLayer {
        alpha = arrival
        scaleX = 0.87f + 0.13f * arrival
        scaleY = scaleX
    }
}

/** The violet and teal glows behind the launch animation, fading in over the plain splash colour. */
internal class LaunchBackdrop {
    private val paint = Paint().apply { isDither = true }
    private var width = 0
    private var height = 0
    private var violet: Shader? = null
    private var teal: Shader? = null

    fun draw(canvas: Canvas, w: Int, h: Int, alpha: Float) {
        if (w <= 0 || h <= 0 || alpha <= 0f) return
        if (w != width || h != height) {
            width = w
            height = h
            val side = maxOf(w, h).toFloat() // An upright phone gets glows as large as a TV's
            violet = glow(w * 0.12f, 0f, side * 0.65f, VIOLET)
            teal = glow(w.toFloat(), h.toFloat(), side * 0.36f, TEAL)
        }
        for (shader in arrayOf(violet, teal)) {
            paint.shader = shader
            paint.alpha = (alpha * 255).roundToInt()
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
    }

    private fun glow(x: Float, y: Float, radius: Float, color: Int) =
        RadialGradient(x, y, radius, color, color and 0xFFFFFF, Shader.TileMode.CLAMP)

    private companion object {
        val VIOLET = Color.rgb(74, 34, 141) // theme-check: ok: the brand's launch animation
        val TEAL = Color.rgb(13, 44, 61) // theme-check: ok: the brand's launch animation
    }
}
