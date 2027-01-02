package com.nuvio.tv.mobile

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nuvio.tv.ui.components.underTopFade
import kotlin.math.roundToInt

/*
 * An upright phone's lists scroll on up behind what is fixed above them (chips, a title) and the clock, fading out, as they
 * run on under the floating bar at the bottom. At rest everything is where it is without this. A list needs two things:
 * [underTop] around its padding and [runsUnderTop] in its modifier; what is fixed above it stays in front with [overList],
 * or the part of the page that holds the list goes behind with [underTopLine]. A TV and a sideways phone keep their edges.
 */

/** More above a list than this is a picture or a video, not a line of chips: the list ends under that, as it did. */
private val MOST_ABOVE = 200.dp

/** The room above one list, in pixels, up to the top of the screen. */
internal class UnderTop {
    private var above by mutableIntStateOf(0)
    /** Its padding has the room ([underTop]): without that its first row would be under the chips. */
    var padded by mutableStateOf(false)
    val room: Int get() = if (padded) above else 0

    fun measure(list: LayoutCoordinates, page: LayoutCoordinates?, status: Int, most: Int) {
        // Nothing for a pop-up's list, nor on the pages drawn behind the status bar themselves (Home).
        val from = page?.takeIf { status > 0 && it.isAttached && list.isAttached && it.findRootCoordinates() == list.findRootCoordinates() }
        above = from?.let { status + it.localPositionOf(list, Offset.Zero).y.roundToInt() }?.takeIf { it in 1..most } ?: 0
    }
}

private class RoomAbove(private val top: UnderTop, private val lift: PageLift, private val usual: PaddingValues, private val density: Density) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = usual.calculateLeftPadding(layoutDirection)
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = usual.calculateRightPadding(layoutDirection)
    override fun calculateBottomPadding(): Dp = usual.calculateBottomPadding() + with(density) { lift.endRoom.toDp() }
    override fun calculateTopPadding(): Dp = usual.calculateTopPadding() + with(density) { top.room.toDp() }
}

/** The padding of the list with [state]: its [usual] one and, on an upright phone, the room [runsUnderTop] adds above it and the floating bar's at its end. */
@Composable
internal fun underTop(state: ScrollableState, usual: PaddingValues = PaddingValues()): PaddingValues {
    val lift = LocalPageLift.current
    if (lift == null || !rememberIsMobileView()) return usual
    val top = remember(lift, state) { lift.topOf(state) }
    DisposableEffect(top) {
        top.padded = true
        onDispose { top.padded = false }
    }
    HasOwnEnd(lift)
    val density = LocalDensity.current
    return remember(top, usual, density) { RoomAbove(top, lift, usual, density) }
}

/**
 * The list with [state] (its padding made by [underTop]) runs on up behind what is above it on an upright phone, and the
 * clock. Put it after the size and before any fade. [behind] false: something else of the page lies behind the list.
 */
@Composable
internal fun Modifier.runsUnderTop(state: ScrollableState, behind: Boolean = true): Modifier {
    val lift = LocalPageLift.current
    if (lift == null || !rememberIsMobileView()) return this
    val top = remember(lift, state) { lift.topOf(state) }
    val status = LocalStatusBarRoom.current
    val most = with(LocalDensity.current) { MOST_ABOVE.roundToPx() }
    return (if (behind) zIndex(-1f) else this)
        .onGloballyPositioned { top.measure(it, lift.page, if (status() > 0) lift.status else 0, most) }
        .layout { measurable, constraints ->
            val room = top.room
            val placeable = measurable.measure(
                constraints.copy(
                    minHeight = if (constraints.minHeight > 0) constraints.minHeight + room else 0,
                    maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + room else constraints.maxHeight
                )
            )
            layout(placeable.width, (placeable.height - room).coerceAtLeast(0)) { placeable.place(0, -room) }
        }
        .pointerInput(top) {
            // A tap between the chips must not open the card that has gone behind them.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.position.y >= top.room) return@awaitEachGesture
                down.consume()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
        .underTopFade({ top.room }, { state.canScrollBackward })
}

/** For what is fixed above a list that [runsUnderTop]: it stays in front. */
@Composable
internal fun Modifier.overList(): Modifier = if (rememberIsMobileView()) zIndex(1f) else this

/** For the part of a page that holds such lists: it is behind the page's top line. */
@Composable
internal fun Modifier.underTopLine(): Modifier = if (rememberIsMobileView()) zIndex(-1f) else this
