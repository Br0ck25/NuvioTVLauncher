package com.nuvio.tv.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent

/**
 * Moving an app the way Projectivy does: "Move" in the app's menu picks it up, the D-pad carries it
 * along the row (or grid), and OK or Back puts it down where it is. The app stays under the focus ring
 * the whole time, so the order is saved as it goes.
 */
@Stable
class AppMoveState {
    /** Package of the app being carried, or null when nothing is. */
    var carrying by mutableStateOf<String?>(null)
        private set

    // The key press that chose "Move" is still ending when carrying starts; its release must not
    // count as the drop. A drop needs a fresh press first.
    private var armed = false

    fun pickUp(packageName: String) {
        carrying = packageName
        carriers += this
        armed = false
    }

    fun drop() {
        carrying = null
        carriers -= this
        armed = false
        steppedAt = 0L
    }

    /** Whether the list says when a step has landed ([landed]); only then does a held button wait for it. */
    internal var followed = false

    // When the last step was taken, 0 once the list shows it.
    private var steppedAt = 0L

    /** The list shows the last step, scrolled to where the app is now. */
    internal fun landed() { steppedAt = 0L }

    /** A fresh press always steps. A held one waits until the last step is on screen (never longer than [STEP_WAIT_MS]). */
    internal fun takeStep(held: Boolean, now: Long): Boolean {
        if (held && followed && steppedAt != 0L && now - steppedAt < STEP_WAIT_MS) return false
        steppedAt = now
        return true
    }

    internal var step: ((Int) -> Unit)? = null

    /**
     * A finger tapped [id] in the list [ids] while something is carried: it goes there and is put down. False when
     * nothing is carried, so the tap does what it always does. (With a remote the list has the keys instead.)
     */
    fun placeAt(id: String, ids: List<String>): Boolean {
        val from = ids.indexOf(carrying ?: return false)
        val to = ids.indexOf(id)
        if (from >= 0 && to >= 0 && from != to) step?.invoke(to - from)
        drop()
        return true
    }

    internal fun arm() { armed = true }
    internal fun isArmed() = armed

    companion object {
        private const val STEP_WAIT_MS = 600L
        private val carriers = mutableSetOf<AppMoveState>()

        /** Something is being carried: a held arrow is its, not the page's to speed through the tiles with. */
        internal val anyCarried: Boolean get() = carriers.isNotEmpty()
    }
}

@Composable
fun rememberAppMoveState(): AppMoveState {
    val move = remember { AppMoveState() }
    DisposableEffect(move) { onDispose { move.drop() } }
    return move
}

/**
 * Put on the list or grid that holds the apps. While an app is being carried it takes the D-pad:
 * left/right step it one place, up/down step it [rowSize] places (1 in a row, so up and down do
 * nothing there), and OK or Back drops it. Everything else passes through as usual.
 *
 * [onStep] gets the number of places to move the carried app (negative is earlier).
 */
fun Modifier.appMoveKeys(
    state: AppMoveState,
    rowSize: () -> Int = { 1 },
    onStep: (Int) -> Unit
): Modifier = also { state.step = onStep }.onPreviewKeyEvent { event ->
    if (state.carrying == null) return@onPreviewKeyEvent false
    val native = event.nativeKeyEvent
    val down = native.action == AndroidKeyEvent.ACTION_DOWN
    fun step(by: Int) { if (state.takeStep(native.repeatCount > 0, native.eventTime)) onStep(by) }
    when (native.keyCode) {
        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> { if (down) step(-1); true }
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> { if (down) step(1); true }
        AndroidKeyEvent.KEYCODE_DPAD_UP -> { if (down && rowSize() > 1) step(-rowSize()); true }
        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> { if (down && rowSize() > 1) step(rowSize()); true }
        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
        AndroidKeyEvent.KEYCODE_ENTER,
        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
        AndroidKeyEvent.KEYCODE_BUTTON_A,
        AndroidKeyEvent.KEYCODE_BACK -> {
            if (down) {
                if (native.repeatCount == 0) state.arm()
            } else if (state.isArmed()) {
                state.drop()
            }
            // Both halves of the press are used up here, so dropping never also opens the app.
            true
        }
        else -> false
    }
}

/** Steps [index] by [delta] but never past either end, so a long step near the edge still moves. */
fun clampedStep(index: Int, delta: Int, lastIndex: Int): Int =
    (index + delta).coerceIn(0, lastIndex) - index
