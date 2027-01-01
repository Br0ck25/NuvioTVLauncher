package com.nuvio.tv.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import com.nuvio.tv.ui.util.tryRequestFocus
import kotlinx.coroutines.delay

/**
 * Keeps what [move] carries whole on screen after each step, [index] being its place in the list, then lets a held
 * button take the next step. Without the wait a held button moved the app faster than the list could scroll: it was
 * gone from the screen until the button was let go.
 */
@Composable
internal fun FollowCarried(move: AppMoveState, index: Int, bring: suspend (Int) -> Unit, focus: suspend () -> Unit = {}) {
    DisposableEffect(move) {
        move.followed = true
        onDispose { move.followed = false }
    }
    LaunchedEffect(move.carrying, index) {
        if (move.carrying == null || index < 0) return@LaunchedEffect
        withFrameNanos { } // the list laid out in its new order
        bring(index)
        focus()
        move.landed()
    }
}

/** Asks for the focus until the tile is there to take it (one that was off screen needs a moment). */
internal suspend fun FocusRequester.focusSoon() {
    repeat(6) {
        if (tryRequestFocus()) return
        delay(40)
    }
}

/** Scrolls a row just far enough to show item [index] whole, clear of the faded edges. */
internal suspend fun LazyListState.bringWhole(index: Int) {
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) scrollToItem(jumpFor(index, layoutInfo.visibleItemsInfo.map { it.index }))
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return scrollToItem(index)
    val off = stickingOut(item.offset, item.size, info.viewportEndOffset - info.afterContentPadding)
    if (off != 0) animateScrollBy(off.toFloat(), tween(STEP_SCROLL_MS))
}

/** The same for a grid that scrolls up and down. */
internal suspend fun LazyGridState.bringWhole(index: Int) {
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) scrollToItem(jumpFor(index, layoutInfo.visibleItemsInfo.map { it.index }))
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return scrollToItem(index)
    val off = stickingOut(item.offset.y, item.size.height, info.viewportEndOffset - info.afterContentPadding)
    if (off != 0) animateScrollBy(off.toFloat(), tween(STEP_SCROLL_MS))
}

/** The first item to show so that [index], not on screen now, comes in at the edge it left by. */
private fun jumpFor(index: Int, visible: List<Int>): Int =
    if (visible.isEmpty() || index < visible.first()) index else (index - visible.size + 2).coerceAtLeast(0)

/** How far an item reaches past the start (negative) or the end of what's shown; 0 when it is whole. */
private fun stickingOut(start: Int, size: Int, end: Int): Int = when {
    start < 0 -> start
    start + size > end -> start + size - end
    else -> 0
}

private const val STEP_SCROLL_MS = 120
