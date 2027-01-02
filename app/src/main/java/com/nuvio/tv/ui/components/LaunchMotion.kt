package com.nuvio.tv.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.R
import kotlin.math.pow
import kotlin.math.roundToInt

/** What both ways of drawing the launch animation share around the logo: where the logo stands, the glow behind it and the zoom it leaves with. */
internal object LaunchMotion {
    /** The animation's square canvas, and its length. */
    const val CANVAS = 1536f
    const val FRAMES = 129f

    /** The logo starts to leave at this frame, while the light is still passing over it. */
    const val EXIT_FRAME = 122f

    /** The logo grows toward the viewer and fades away in this time. */
    const val EXIT_MS = 400

    /** The start-up icon stands still this long before the animation moves. */
    const val HOLD_MS = 350L
    private const val BACKDROP_IN_MS = 517f

    /** The logo's size on its way out, [exit] going from 0 to 1. */
    fun exitScale(exit: Float): Float = 1f + 3.4f * exit.coerceIn(0f, 1f).pow(3)

    /** How visible the logo still is on its way out. */
    fun exitLogoAlpha(exit: Float): Float = 1f - ((exit - 0.3f) / 0.5f).coerceIn(0f, 1f)

    /** How visible the splash as a whole still is: it goes a little later than the logo starts to. */
    fun exitAlpha(exit: Float): Float = 1f - ((exit - 0.7f) / 0.3f).coerceIn(0f, 1f)

    /** How visible the glow is, [elapsedMs] after the start-up icon appeared. */
    fun backdropAlpha(elapsedMs: Float): Float = easeOut((elapsedMs / BACKDROP_IN_MS).coerceIn(0f, 1f))

    fun easeOut(t: Float): Float = 1f - (1f - t).pow(3)

    fun easeInOut(t: Float): Float = if (t < 0.5f) 4f * t.pow(3) else 1f - (2f - 2f * t).pow(3) / 2f

    fun easeInOutSoft(t: Float): Float = if (t < 0.5f) 2f * t * t else 1f - (2f - 2f * t).pow(2) / 2f

    /** How far [frame] is from [from] to [to], 0 to 1. */
    fun part(frame: Float, from: Float, to: Float): Float = ((frame - from) / (to - from)).coerceIn(0f, 1f)

    /** The finished logo's size in the animation at [frame], from when its tag appears. */
    fun logoScale(frame: Float): Float = LOGO_SCALE * (0.965f + 0.035f * easeInOutSoft(part(frame, 56f, EXIT_FRAME)))

    /** How far NUVIO has risen to make room for ULTRA. */
    fun wordRise(frame: Float): Float = -44.95f * easeInOut(part(frame, 57f, 79f))

    /** The word stands this far right of where the original animation drew it, and the logo is centred on half of it. */
    const val WORD_SHIFT = 98.496f
    private const val LOGO_SCALE = 440f / 480f
}

private val ArrivalEasing = Easing { LaunchMotion.easeOut(it) }

/** For a page's content while the launch animation is over it ([covered]): it waits out of sight, then floats in as the logo zooms away. */
@Composable
internal fun Modifier.arrivesAfterLaunch(covered: Boolean): Modifier {
    val arrival by animateFloatAsState(
        targetValue = if (covered) 0f else 1f,
        // Out as quickly as the splash comes in, in once the logo is gone.
        animationSpec = if (covered) tween(200) else tween(267, delayMillis = 300, easing = ArrivalEasing),
        label = "arrivesAfterLaunch" // theme-check: ok: animation debug label
    )
    return graphicsLayer {
        alpha = arrival
        scaleX = 0.86f + 0.14f * arrival
        scaleY = scaleX
    }
}

/** The launch animation's own background, for the page it leads to: nothing changes behind the logo as it goes. */
@Composable
internal fun Modifier.launchBackground(): Modifier {
    val context = LocalContext.current
    return drawWithCache {
        val backdrop = LaunchBackdrop(context)
        onDrawBehind { drawIntoCanvas { backdrop.draw(it.nativeCanvas, size.width.toInt(), size.height.toInt(), 1f) } }
    }
}

/** The launch animation's background: a violet and a teal glow, fading in over the plain splash colour. */
internal class LaunchBackdrop(context: Context) {
    private val background = context.getColor(R.color.splash_background)
    private val paint = Paint().apply { isDither = true }
    private var width = 0
    private var height = 0
    private var violet: Shader? = null
    private var teal: Shader? = null

    fun draw(canvas: Canvas, w: Int, h: Int, alpha: Float) {
        if (w <= 0 || h <= 0) return
        canvas.drawColor(background)
        if (alpha <= 0f) return
        if (w != width || h != height) {
            width = w
            height = h
            val side = maxOf(w, h).toFloat() // An upright phone gets glows as large as a TV's
            violet = glow(w * 0.12f, 0f, side * if (h > w) 0.68f else 0.62f, VIOLET, 0.5f)
            teal = glow(w.toFloat(), h.toFloat(), side * if (h > w) 0.415f else 0.38f, TEAL, 0.5f)
        }
        for (shader in arrayOf(violet, teal)) {
            paint.shader = shader
            paint.alpha = (alpha * 255).roundToInt()
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
    }

    private fun glow(x: Float, y: Float, radius: Float, color: Int, halfway: Float) = RadialGradient(
        x, y, radius,
        intArrayOf(color, Color.argb((halfway * 255).roundToInt(), Color.red(color), Color.green(color), Color.blue(color)), color and 0xFFFFFF),
        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
    )

    private companion object {
        val VIOLET = Color.rgb(75, 36, 144) // theme-check: ok: the brand's launch animation
        val TEAL = Color.rgb(16, 48, 63) // theme-check: ok: the brand's launch animation
    }
}
