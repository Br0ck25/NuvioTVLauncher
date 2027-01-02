package com.nuvio.tv.ui.components

import android.os.SystemClock
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize

/**
 * A button that opens a menu. Every menu the press opens ([NuvioMenuDialog], [NuvioChoiceMenu], MuiMenu) drops down from
 * it, in one shape with the button, as nuTube's settings do from the profile picture. The menu may be drawn anywhere; it
 * is opened as before, by [open]. Draw the button with the modifier and the press it is given.
 * A button that shows its name says what the menu is, so the menu leaves its title out; round an icon alone it has one.
 * [field]: a wide box that shows its own name and value. [named]: a round button with its name under it.
 */
@Composable
internal fun MenuButton(open: () -> Unit, field: Boolean = false, named: Boolean = false, button: @Composable (place: Modifier, open: () -> Unit) -> Unit) {
    val spot = remember { MenuButtonSpot(field, named) }
    val around = currentCompositionLocalContext
    SideEffect {
        spot.button = button
        spot.around = around
        spot.open = open
    }
    button(spot.place, spot.press)
}

/** Where a [MenuButton] is, and how to draw it again in the top of its menu. */
internal class MenuButtonSpot(val field: Boolean = false, private val named: Boolean = false) {
    /** Its place on the screen, in pixels. */
    var bounds by mutableStateOf(Rect.Zero)
        private set
    val place: Modifier = Modifier.onGloballyPositioned { bounds = Rect(it.positionOnScreen(), it.size.toSize()) }
    var open: () -> Unit = {}
    var button: @Composable (Modifier, () -> Unit) -> Unit by mutableStateOf({ _, _ -> })
    var around: CompositionLocalContext? = null
    val press: () -> Unit = {
        pressed = this
        pressedAt = SystemClock.uptimeMillis()
        open()
    }

    /** The button showed its name when it was this size: always, or a round one that the highlight had widened. */
    fun saysName(was: Rect): Boolean = field || named || isWide(was)

    private fun isWide(was: Rect) = was.width > was.height * NAMED_FROM

    /** The button as it was on the page, over the one there: a tap on it closes the menu, the remote passes it by. */
    @Composable
    fun Again(was: Rect, onTap: () -> Unit) {
        val density = LocalDensity.current
        val wide = isWide(was)
        Box(
            Modifier
                .clearAndSetSemantics { }
                .focusProperties { canFocus = false }
                .pointerInput(onTap) { detectTapGestures { onTap() } },
        ) {
            Box(
                with(density) { Modifier.sizeIn(minWidth = was.width.toDp(), minHeight = was.height.toDp(), maxWidth = if (field) was.width.toDp() else Dp.Unspecified, maxHeight = was.height.toDp()) },
                propagateMinConstraints = true,
            ) {
                val draw: @Composable () -> Unit = { CompositionLocalProvider(LocalShowsName provides wide) { button(Modifier, onTap) } }
                around?.let { CompositionLocalProvider(it, draw) } ?: draw()
            }
        }
    }

    companion object {
        private var pressed: MenuButtonSpot? = null
        private var pressedAt = 0L

        /** The button just pressed, once: a menu opened some other way (hold OK) must not drop from an old one. */
        fun take(): MenuButtonSpot? = pressed
            .also { pressed = null }
            ?.takeIf { SystemClock.uptimeMillis() - pressedAt < JUST_NOW_MS && !it.bounds.isEmpty }

        private const val JUST_NOW_MS = 2_000L
        private const val NAMED_FROM = 1.5f
    }
}

/** True in a menu's copy of a round button that was showing its name when it was pressed. */
internal val LocalShowsName = compositionLocalOf { false }
