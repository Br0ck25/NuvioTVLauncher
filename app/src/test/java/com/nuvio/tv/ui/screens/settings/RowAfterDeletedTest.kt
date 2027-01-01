package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RowAfterDeletedTest {
    @get:Rule val compose = createComposeRule()

    /** Deletes [name] out of a, b, c (with an Add row under them) with the highlight on it, and checks it is on [next] after. */
    private fun deleting(name: String, next: String) {
        var lists by mutableStateOf(listOf("a", "b", "c"))
        var deleting by mutableStateOf<String?>(null)
        lateinit var rows: RowAfterDeleted
        compose.setContent {
            rows = rememberRowAfterDeleted(deleting)
            Column {
                Box(Modifier.size(50.dp).testTag("pages").focusable())
                lists.forEachIndexed { i, row -> key(row) {
                    Box(with(rows) { Modifier.follows(lists.getOrNull(i - 1)) }.size(50.dp).testTag(row).focusable())
                } }
                Box(with(rows) { Modifier.follows(lists.lastOrNull()) }.size(50.dp).testTag("add").focusable())
            }
        }
        compose.onNodeWithTag(name).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag(name).assertIsFocused()
        compose.runOnIdle { deleting = name }
        compose.runOnIdle { rows.takeHighlight(); lists = lists - name; deleting = null }
        compose.onNodeWithTag(next).assertIsFocused()
    }

    @Test fun `deleting the first puts the highlight on the next one`() = deleting("a", next = "b")

    @Test fun `deleting one in between does too`() = deleting("b", next = "c")

    @Test fun `deleting the last one puts it on Add`() = deleting("c", next = "add")
}
