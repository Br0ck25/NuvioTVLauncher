package com.nuvio.tv.mobile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** Off by this much of its size, the window closes; a throw counts for this many seconds of its speed. */
private const val CLOSES = 0.4f
private const val THROW = 0.15f
private const val CLOSE_MS = 160

/** The picture-in-picture window's width on a phone: a TV's share of an upright phone left no room for its buttons. */
@Composable
internal fun mobilePipFraction(tv: Float): Float = when {
    rememberIsMobileView() -> (tv + 0.2f).coerceAtMost(0.7f)
    // Held sideways it stays under a title page's row of buttons.
    rememberIsCompact() -> (tv - 0.06f).coerceAtLeast(0.3f)
    else -> tv
}

/** Where the window is and how far it can go, in pixels; its layout sets it ([com.nuvio.tv.launcher.PipFrame]). */
internal class PipPlace {
    var x = 0f
        private set
    var y = 0f
        private set
    private var left = 0f
    private var right = 0f
    private var top = 0f
    private var bottom = 0f

    fun limits(left: Float, right: Float, top: Float, bottom: Float) {
        this.left = left
        this.right = right.coerceAtLeast(left)
        this.top = top
        this.bottom = bottom.coerceAtLeast(top)
    }

    fun at(x: Float, y: Float) { this.x = x; this.y = y }

    /** At [share], 0 to 1 of the way between the limits. */
    fun at(share: Offset) = at(left + (right - left) * share.x, top + (bottom - top) * share.y)

    /** The nearest place to one [by] away. */
    fun within(by: Offset) = Offset((x + by.x).coerceIn(left, right), (y + by.y).coerceIn(top, bottom))

    fun share(at: Offset) = Offset(if (right > left) (at.x - left) / (right - left) else 0f, if (bottom > top) (at.y - top) / (bottom - top) else 0f)

    /** How much of its [size] is past the sides or the bottom when it is [by] away, 0 to 1. Up it only stops. */
    fun off(by: Offset, size: IntSize): Float {
        if (size.width == 0 || size.height == 0) return 0f
        return maxOf((left - x - by.x) / size.width, (x + by.x - right) / size.width, (y + by.y - bottom) / size.height).coerceIn(0f, 1f)
    }

    /** How far down it goes before it is past the bottom. */
    val below: Float get() = bottom - y
}

/**
 * A finger drags the window, and it stays where it is let go, anywhere on the screen. Pulled or thrown off a side or
 * the bottom it closes, as in the YouTube app. Off while not [enabled].
 */
@Composable
internal fun Modifier.mobilePipDrag(place: PipPlace, enabled: Boolean = true, close: () -> Unit, leave: (share: Offset) -> Unit): Modifier {
    if (!rememberIsPhoneDevice() || !enabled) return this
    val leaving = rememberUpdatedState(leave)
    val closing = rememberUpdatedState(close)
    val scope = rememberCoroutineScope()
    val pulled = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    // At once, in the same frame as the window's new place.
    fun now(work: suspend () -> Unit) { scope.launch(start = CoroutineStart.UNDISPATCHED) { work() } }
    return pointerInput(place) {
        var total = Offset.Zero
        val speed = VelocityTracker()
        fun letGo() {
            val to = place.within(total)
            val rest = Offset(place.x, place.y) + total - to
            leaving.value(place.share(to))
            now { pulled.snapTo(rest); pulled.animateTo(Offset.Zero) }
        }
        detectDragGestures(
            onDragStart = { total = Offset.Zero; speed.resetTracking() },
            onDragCancel = { letGo() },
            onDragEnd = {
                // Where a throw would carry it, not just where the finger let go.
                val thrown = speed.calculateVelocity().let { total + Offset(it.x, it.y) * THROW }
                if (place.off(total, size) > CLOSES || (place.off(thrown, size) > CLOSES && place.off(total, size) > 0f)) {
                    val down = total.y > place.below && total.y >= abs(total.x)
                    now {
                        // Out of sight first, the way it was going.
                        val gone = if (down) Offset(pulled.value.x, place.below + size.height * 1.5f) else Offset(total.x + sign(total.x) * size.width * 1.5f, pulled.value.y)
                        pulled.animateTo(gone, tween(CLOSE_MS))
                        closing.value()
                        pulled.snapTo(Offset.Zero)
                    }
                } else letGo()
            },
        ) { change, amount ->
            change.consume()
            total += amount
            speed.addPosition(change.uptimeMillis, total)
            now { pulled.snapTo(total) }
        }
    }.graphicsLayer {
        translationX = pulled.value.x
        translationY = pulled.value.y
        alpha = 1f - place.off(pulled.value, IntSize(size.width.toInt(), size.height.toInt())) * 0.8f
    }
}
