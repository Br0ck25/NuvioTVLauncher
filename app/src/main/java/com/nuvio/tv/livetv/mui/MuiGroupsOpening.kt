package com.nuvio.tv.livetv.mui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The guide's group list while it opens, until it has the highlight. The first time after full screen the list is built
 * from nothing, which can take a slow TV longer than the wait before a stuck list is put away.
 */
internal class MuiGroupsOpening {
    private var waiting by mutableIntStateOf(0)
    val busy get() = waiting > 0

    /** Gives [list] the highlight, at the row [target] names; false when it never got there. */
    suspend fun land(list: LazyListState, isOpen: () -> Boolean, target: () -> Pair<Int, FocusRequester>): Boolean {
        waiting++
        try {
            return withTimeoutOrNull(LIMIT_MS) {
                repeat(2) { withFrameNanos { } }
                val (at, requester) = target()
                if (list.layoutInfo.visibleItemsInfo.none { it.index == at }) runCatching { list.scrollToItem((at - 3).coerceAtLeast(0)) }
                repeat(8) {
                    withFrameNanos { }
                    // Put away meanwhile: a list sliding shut must not take the highlight with it.
                    if (!isOpen() || runCatching { requester.requestFocus() }.getOrDefault(false)) return@withTimeoutOrNull true
                    delay(30)
                }
                false
            } == true
        } finally {
            waiting--
        }
    }

    private companion object { const val LIMIT_MS = 3_000L }
}
