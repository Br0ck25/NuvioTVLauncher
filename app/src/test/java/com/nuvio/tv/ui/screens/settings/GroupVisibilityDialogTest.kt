package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nuvio.tv.livetv.ui.RowGroupOption
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNoTextCut
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class GroupVisibilityDialogTest {
    @get:Rule val compose = createComposeRule()
    private val groups = listOf(RowGroupOption("a::News", "News", "Provider", 12), RowGroupOption("b::Kids", "Kids", "Other", 3))
    private var hidden by mutableStateOf(setOf("b::Kids"))

    private fun show(groups: List<RowGroupOption> = this.groups) {
        compose.setContent { NuvioTheme { GroupVisibilityDialog(groups, hidden, { id, shown -> hidden = if (shown) hidden - id else hidden + id }, {}) } }
        compose.waitForIdle()
    }

    @Test @Config(qualifiers = "w360dp-h740dp-port-xhdpi") fun `each switch shows or hides its category at once`() {
        show()
        compose.assertNoTextCut()
        compose.onNodeWithText("News", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Kids", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(setOf("a::News"), hidden)
    }

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV, also with no playlists`() {
        asTelevision()
        show(emptyList())
        compose.assertNoTextCut()
    }
}
