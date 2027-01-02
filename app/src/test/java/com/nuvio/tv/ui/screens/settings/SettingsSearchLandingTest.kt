package com.nuvio.tv.ui.screens.settings

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.focusable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A search result lands on its setting, or on the row that opens it or turns it on while the setting itself isn't there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SettingsSearchLandingTest {
    @get:Rule val compose = createComposeRule()

    private var rows by mutableStateOf(List(30) { "Row $it" })
    private var dimmed: String? = null
    private val jump = SettingsSearchJump(SettingsSearchDestination(SettingsCategory.PLAYBACK), "Row 25", fallback = "Row 12")

    @Composable
    private fun Row(title: String) = Text(title, Modifier.height(80.dp).testTag(title).settingsSearchTarget(title, enabled = title != dimmed).focusProperties { canFocus = title != dimmed }.focusable())

    private fun open(list: Boolean) = compose.setContent {
        CompositionLocalProvider(LocalSettingsSearchJump provides jump) {
            if (list) LazyColumn(state = rememberSettingsSearchListState()) { items(rows) { Row(it) } } else Column { rows.forEach { Row(it) } }
        }
    }

    private fun lands(title: String) {
        compose.waitUntil(5_000) { jump.landed }
        compose.waitForIdle()
        compose.onNodeWithTag(title).assertIsFocused()
    }

    @Test fun `a list lands on the setting, not on the row above it that opens it`() {
        open(list = true)
        lands("Row 25")
    }

    @Test fun `a list without the setting lands on the row that opens it`() {
        rows = rows - "Row 25"
        open(list = true)
        lands("Row 12")
    }

    @Test fun `a list waits for a setting that comes a moment later`() {
        val all = rows
        rows = rows - "Row 25"
        compose.mainClock.autoAdvance = false
        open(list = true)
        compose.mainClock.advanceTimeBy(150)
        rows = all
        compose.mainClock.autoAdvance = true
        lands("Row 25")
    }

    @Test fun `a dimmed setting gives the highlight to the one above it, which turns it on`() {
        dimmed = "Row 25"
        open(list = true)
        lands("Row 24")
    }

    @Test fun `a page without a list does the same`() {
        open(list = false)
        lands("Row 25")
    }

    @Test fun `a page without a list and without the setting lands on the row that opens it`() {
        rows = rows - "Row 25"
        open(list = false)
        lands("Row 12")
    }
}
