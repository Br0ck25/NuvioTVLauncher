package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.nuvio.tv.ui.util.tryRequestFocus

/**
 * A list whose highlighted row is about to be deleted: the row after it takes the highlight first. Left to itself, the
 * highlight went to the list of settings pages on the left.
 */
internal class RowAfterDeleted(private val deleting: String?, private val requester: FocusRequester) {
    /** On each row that can follow another, and on the one after the last: [previous] is the id of the row before it. */
    fun Modifier.follows(previous: String?): Modifier =
        if (deleting != null && deleting == previous) focusRequester(requester) else this

    /** Called as the delete is confirmed, before the row leaves. */
    fun takeHighlight() { requester.tryRequestFocus() }
}

/** [deleting]: the id of the row whose delete is being asked about, or null. */
@Composable
internal fun rememberRowAfterDeleted(deleting: String?): RowAfterDeleted {
    val requester = remember { FocusRequester() }
    return remember(deleting) { RowAfterDeleted(deleting, requester) }
}
