package com.nuvio.tv.ui.screens.profile

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.ui.components.LaunchAnimationGpu
import com.nuvio.tv.ui.components.LaunchMotion
import com.nuvio.tv.ui.components.LogoPainter
import com.nuvio.tv.ui.components.SmoothClock
import com.nuvio.tv.ui.components.SurfaceAnimation
import com.nuvio.tv.ui.components.SurfaceAnimationView
import com.nuvio.tv.ui.components.VersionTag
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The loading ring around the picked picture: one arc going round, which closes when Home is ready. */
internal class LoadingRing {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val colors = LinearGradient(-RADIUS, -RADIUS, RADIUS, RADIUS, RING, null, Shader.TileMode.CLAMP)

    /** Around the picture [at], [waited] milliseconds after the pick; [away] opens it out as the page leaves. */
    fun draw(canvas: Canvas, at: Rect, waited: Float, closing: Float, alpha: Float, away: Float = 0f) {
        if (alpha <= 0f || at.width <= 0f) return
        val formed = ProfileArrival.ringFormed(waited)
        val scale = at.width / 192f * (1f + 0.25f * LaunchMotion.easeOut(away))
        canvas.save()
        canvas.translate(at.center.x, at.center.y)
        canvas.scale(scale, scale)
        paint.shader = null
        paint.color = Color.WHITE
        stroke(5f, 0.12f * alpha)
        canvas.drawCircle(0f, 0f, RADIUS, paint)
        val open = 1f + (0.28f - 1f) * LaunchMotion.easeInOutSoft(formed) + 0.06f * sin(waited * 0.06f / 13f) * formed
        val sweep = (open + (1f - open) * LaunchMotion.easeInOutSoft(LaunchMotion.part(closing, 0f, 0.91f))).coerceIn(0f, 1f)
        canvas.rotate((waited - ProfileArrival.RING_AT_MS) * 0.276f)
        paint.shader = colors
        for (glow in GLOW) arc(canvas, sweep, glow, 0.1f * alpha)
        arc(canvas, sweep, 6f, alpha)
        canvas.restore()
    }

    private fun stroke(width: Float, alpha: Float) {
        paint.strokeWidth = width
        paint.alpha = (alpha * 255).roundToInt()
    }

    private fun arc(canvas: Canvas, sweep: Float, width: Float, alpha: Float) {
        stroke(width, alpha)
        canvas.drawArc(-RADIUS, -RADIUS, RADIUS, RADIUS, 0f, 360f * sweep, false, paint)
    }

    private companion object {
        const val RADIUS = 115f
        val RING = intArrayOf(0xFF55F0F7.toInt(), 0xFF7C6CF5.toInt(), 0xFFD966EC.toInt()) // theme-check: ok: the launch animation's ring
        val GLOW = floatArrayOf(30f, 25f, 20f, 15f, 10f)
    }
}

/** What [ProfileArrival] asks of the surface that draws the ring and the logo's light. */
internal interface ArrivalSurface {
    /** Closes the ring; returns the ring's own time then, in milliseconds since the pick. */
    suspend fun close(): Float

    /** Fades the surface away, quickly. */
    fun letGo()
}

/** The loading ring and the light over the logo, drawn on their own thread so that they stay smooth while Home is built. */
@RequiresApi(Build.VERSION_CODES.Q)
private class ArrivalPlayer(context: Context, pickedNanos: Long, private val onFirstFrame: () -> Unit) : SurfaceAnimation("ProfileArrival"), ArrivalSurface {
    /** Where the picked picture and the logo are on the page; set from the main thread. */
    @Volatile var picture: Rect = Rect.Zero
    @Volatile var logoBox: Rect? = null

    private val closed = CompletableDeferred<Float>()

    // Everything below is only touched on the animation's thread.
    private val ring = LoadingRing()
    private val clock = SmoothClock(pickedNanos)
    private var logo: LogoPainter? = null
    private var tag: VersionTag? = null
    private var shown = false
    private var closing = false
    private var closingFrom = -1f
    private var fading = false
    private var fadingFrom = -1f

    init {
        handler.post {
            logo = LogoPainter.load(context)
            tag = VersionTag(context, VersionTag.Place.Profiles)
            scheduleFrame()
        }
    }

    override suspend fun close(): Float {
        handler.post { closing = true; scheduleFrame() }
        return closed.await()
    }

    override fun letGo() {
        handler.post { fading = true; scheduleFrame() }
    }

    override fun onFrame(frameTimeNanos: Long): Boolean {
        val lit = logo ?: return false // Not read: the page goes on drawing it all itself
        val box = logoBox
        if (box == null || picture.isEmpty) return true
        val now = clock.at(frameTimeNanos)
        if (closing && closingFrom < 0f) closingFrom = now
        if (fading && fadingFrom < 0f) fadingFrom = now
        val close = if (closingFrom < 0f) 0f else LaunchMotion.part(now, closingFrom, closingFrom + ProfileArrival.RING_CLOSES_MS)
        val alpha = if (fadingFrom < 0f) 1f else 1f - LaunchMotion.part(now, fadingFrom, fadingFrom + FADE_MS)
        val drawn = draw(frameTimeNanos) { canvas ->
            canvas.drawColor(0, PorterDuff.Mode.CLEAR)
            if (alpha <= 0f) return@draw
            canvas.save()
            canvas.translate(box.left, box.top)
            lit.draw(canvas, box.width, box.height, tag, if (close < 1f) ProfileArrival.lightAt(now) else 0f)
            canvas.restore()
            ring.draw(canvas, picture, now, close, 1f)
            if (alpha < 1f) canvas.drawColor(Color.argb((alpha * 255).roundToInt(), 0, 0, 0), PorterDuff.Mode.DST_IN)
        }
        if (drawn && !shown) {
            shown = true
            mainHandler.post(onFirstFrame)
        }
        if (close >= 1f) closed.complete(now)
        // Without a surface it waits for the next one, but the ring still closes.
        return alpha > 0f && (drawn || closing && close < 1f)
    }

    private companion object {
        const val FADE_MS = 50f
    }
}

private const val SETTLING_FRAMES = 60

/** Draws the ring and the logo's light of [arrival] on a surface of their own, where the graphics chip can. */
@Composable
internal fun ArrivalOnSurface(arrival: ProfileArrival) {
    val context = LocalContext.current.applicationContext ?: return
    val supported by produceState(false) { value = withContext(Dispatchers.Default) { LaunchAnimationGpu.surfaceSupported(context) } }
    if (!supported || !arrival.active || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val player = remember(arrival.pickedNanos) { ArrivalPlayer(context, arrival.pickedNanos) { arrival.onSurfaceShown() } }
    DisposableEffect(player) {
        LaunchAnimationGpu.markSurfaceStarted(context)
        arrival.surface = player
        onDispose {
            if (arrival.surface === player) arrival.onSurfaceGone()
            player.release()
            LaunchAnimationGpu.markSurfaceFinished(context)
        }
    }
    LaunchedEffect(player) {
        // The picture's card still grows and gives a little under the press in the first moments.
        repeat(SETTLING_FRAMES) {
            withFrameNanos { }
            player.picture = arrival.pictureAt
            player.logoBox = arrival.logoAt
        }
    }
    SurfaceAnimationView(player)
}
