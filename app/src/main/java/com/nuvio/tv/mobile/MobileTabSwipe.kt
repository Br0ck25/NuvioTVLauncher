package com.nuvio.tv.mobile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch

/** Let go this far across the page (a part of its width), or this fast (pixels a second), the next tab comes. */
private const val FAR = 0.25f
private const val FAST = 900f

/** Which way a sideways pull goes: 1 the tab after, -1 the one before, 0 back to where it was. [pulled]: a part of the width, minus to the left. */
internal fun tabStep(pulled: Float, speed: Float, index: Int, count: Int): Int {
    val step = when {
        pulled < -FAR || (speed < -FAST && pulled < 0f) -> 1
        pulled > FAR || (speed > FAST && pulled > 0f) -> -1
        else -> 0
    }
    return if (index + step in 0 until count) step else 0
}

/** Upright phone: the page follows a finger sideways and goes to the tab beside the one that's open. Rows that go sideways themselves keep the finger. */
@Composable
internal fun Modifier.mobileTabSwipe(index: Int, count: Int, onPick: (Int) -> Unit): Modifier {
    if (!rememberIsMobileView() || count < 2 || index < 0) return this
    val shift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var width by remember { mutableIntStateOf(1) }
    val pick by rememberUpdatedState(onPick)
    val way = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val pull = rememberDraggableState { by ->
        // Past the first and the last tab there is nothing: the page barely gives.
        val to = shift.value + by
        val gives = tabStep(way * if (to > 0f) 1f else -1f, 0f, index, count) != 0
        scope.launch { shift.snapTo(shift.value + if (gives) by else by * 0.2f) }
    }
    return onSizeChanged { width = it.width.coerceAtLeast(1) }
        .draggable(pull, Orientation.Horizontal, onDragStopped = { speed ->
            val step = tabStep(way * shift.value / width, way * speed, index, count)
            if (step == 0) shift.animateTo(0f, tween(180)) else {
                shift.animateTo(-way * step * width, tween(140))
                pick(index + step)
                shift.snapTo(way * step * width * 0.35f)
                shift.animateTo(0f, tween(200))
            }
        })
        .graphicsLayer { translationX = shift.value }
}
