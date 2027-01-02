package com.nuvio.tv.ui.pages

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.mui.MuiSearchModel
import com.nuvio.tv.livetv.mui.MuiSearchTab
import com.nuvio.tv.livetv.mui.tabsFor
import com.nuvio.tv.livetv.ui.SearchScope
import com.nuvio.tv.livetv.ui.parseSearchOrder
import com.nuvio.tv.livetv.ui.searchOrderText
import com.nuvio.tv.livetv.ui.searchSectionsOff
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.screens.settings.SearchResultsSettings
import com.nuvio.tv.ui.screens.settings.placeSearchKinds
import com.nuvio.tv.ui.testing.EveryScreen
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/** Settings > Home Content > Search Results, with Music off. */
class SearchResultsSettingsTest : EveryScreen("search results settings") {
    private var settings by mutableStateOf(LiveTvSettings(showInSidebar = true, onDemandEnabled = true, searchOrder = "catalog,live,ondemand,nutube,!music"))
    private lateinit var view: android.view.View

    @Composable override fun Page() {
        view = LocalView.current
        SearchResultsSettings(MuiSearchModel("", settings, MuiSearchTab.EVERYTHING, tabsFor(settings), SearchScope(true, true, true), {}, { settings = it(settings) }))
    }

    private fun later() { compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle() }
    private fun press(code: Int) {
        compose.runOnIdle { listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { view.dispatchKeyEvent(KeyEvent(it, code)) } }
        later()
    }
    private fun open() {
        asTelevision()
        compose.setContent { NuvioTheme { Page() } }
        later()
    }

    @Test fun `OK on the handle picks a kind up, Down moves it and OK puts it down`() {
        open()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.picture("search results settings moving")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("live,catalog,ondemand,nutube,!music", settings.searchOrder)
    }

    @Test fun `the switch turns a kind off and on, and the last one stays on`() {
        open()
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("!catalog,live,ondemand,nutube,!music", settings.searchOrder)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("catalog,live,ondemand,nutube,!music", settings.searchOrder)
        settings = settings.copy(searchOrder = "catalog,!live,!ondemand,!nutube,!music")
        later()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("catalog,!live,!ondemand,!nutube,!music", settings.searchOrder)
    }

    @Test fun `the rows below change the search's other settings`() {
        open()
        compose.onNode(hasText("Live TV Results Look") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        later()
        assertEquals("list", settings.searchResultsView)
        compose.onNode(hasText("Live TV Results Look") and hasClickAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        later()
        compose.picture("search results settings below")
    }

    @Test fun `an order saved before keeps its place, with the new kinds after it`() {
        assertEquals(listOf("catalog", "live", "ondemand", "nutube", "music"), parseSearchOrder("catalog,live"))
        assertEquals(emptySet<String>(), searchSectionsOff("catalog,live,ondemand"))
        val saved = searchOrderText(listOf("music", "live", "catalog", "ondemand", "nutube"), setOf("live"))
        assertEquals(listOf("music", "live", "catalog", "ondemand", "nutube"), parseSearchOrder(saved))
        assertEquals(setOf("live"), searchSectionsOff(saved))
        assertEquals(listOf("music", "live", "catalog"), placeSearchKinds(listOf("catalog", "live", "music"), listOf("music", "catalog")))
    }
}
