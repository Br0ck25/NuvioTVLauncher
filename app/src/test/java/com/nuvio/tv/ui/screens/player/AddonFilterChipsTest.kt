package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class AddonFilterChipsTest {
    @get:Rule val compose = createComposeRule()

    /** It went to whatever took it first, a source card below, and back: the page flickered as if it loaded again. */
    @Test fun `the highlight goes from Refresh to All and nowhere in between`() {
        asTelevision()
        val outside = mutableListOf<Boolean>()
        val row = mutableListOf<Boolean>()
        compose.setContent { NuvioTheme { Column {
            Box(Modifier.onFocusChanged { row += it.hasFocus }) {
                AddonFilterChips(addons = listOf("One", "Two"), selectedAddon = null, onRefresh = {}, onAddonSelected = {})
            }
            Box(Modifier.size(100.dp).onFocusChanged { outside += it.isFocused }.focusable())
        } } }
        val all = compose.onNode(hasText("All") and isFocusable(), useUnmergedTree = false)
        all.performKeyInputFocus()
        press(Key.DirectionLeft)
        compose.onNode(hasContentDescription("Refresh", substring = true) and isFocusable()).assertIsFocused()
        outside.clear(); row.clear()
        press(Key.DirectionRight)
        all.assertIsFocused()
        assertEquals("the row lost the highlight on the way", emptyList<Boolean>(), row.filter { !it })
        assertEquals(emptyList<Boolean>(), outside.filter { it })
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performKeyInputFocus() {
        performSemanticsActionFocus()
        compose.waitForIdle()
    }
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performSemanticsActionFocus() {
        val node = fetchSemanticsNode()
        compose.runOnUiThread { node.config[androidx.compose.ui.semantics.SemanticsActions.RequestFocus].action?.invoke() }
    }
    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }
}
