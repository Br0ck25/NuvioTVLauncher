package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.mui.MuiSearchModel
import com.nuvio.tv.livetv.mui.MuiSearchTab
import com.nuvio.tv.livetv.mui.RESULT_VIEWS
import com.nuvio.tv.livetv.mui.after
import com.nuvio.tv.livetv.mui.muiSearchStartTab
import com.nuvio.tv.livetv.mui.rememberMuiSearch
import com.nuvio.tv.livetv.mui.resultsView
import com.nuvio.tv.livetv.mui.resultsViewName
import com.nuvio.tv.livetv.mui.tabName
import com.nuvio.tv.livetv.ui.LiveTvSearchBridge
import com.nuvio.tv.livetv.ui.parseSearchOrder
import com.nuvio.tv.livetv.ui.searchOrderText
import com.nuvio.tv.livetv.ui.searchSectionsOff
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import com.nuvio.tv.ui.components.TvReorderList
import com.nuvio.tv.ui.components.pageBackground
import com.nuvio.tv.ui.theme.NuvioTheme

/** Settings > Home Content > Search Results: what a search shows, and in what order. Search's filter menu opens it too. */
@Composable
internal fun SearchResultsSettingsScreen() {
    val model = rememberMuiSearch() ?: return
    Box(Modifier.fillMaxSize().pageBackground()) { SearchResultsSettings(model) }
}

/** The kinds of result [shown], in their new order, back in the places they had among [all] (one that is off in the menu keeps its own). */
internal fun placeSearchKinds(all: List<String>, shown: List<String>): List<String> {
    val next = shown.iterator()
    return all.map { if (it in shown) next.next() else it }
}

@Composable
internal fun SearchResultsSettings(model: MuiSearchModel) {
    val s = model.settings
    val off = searchSectionsOff(s.searchOrder)
    val saved = parseSearchOrder(s.searchOrder).filter { it in model.tabs }
    var moving by remember { mutableStateOf<String?>(null) }
    var moved by remember { mutableStateOf<List<String>?>(null) } // Until it is saved
    val kinds = moved ?: saved
    LaunchedEffect(saved) { if (moving == null) moved = null }
    val handles = remember { mutableMapOf<String, FocusRequester>() }
    val touch = rememberIsPhoneDevice()
    LaunchedEffect(Unit) {
        if (touch) return@LaunchedEffect
        repeat(2) { withFrameNanos { } }
        runCatching { handles[kinds.first()]?.requestFocus() }
    }

    fun save(change: (LiveTvSettings) -> String) = model.update { it.copy(searchOrder = change(it)) }

    SettingsStandaloneScaffold(stringResource(R.string.usenet_section_search), stringResource(R.string.search_results_page_desc)) {
        val scroll = rememberScrollState()
        Box(Modifier.fillMaxSize()) {
            TvReorderList(
                items = kinds,
                key = { it },
                canMove = { moving == null },
                movingKey = moving,
                onStartMove = { moved = saved; moving = it },
                onMoveBy = { kind, by ->
                    val to = kinds.indexOf(kind) + by
                    if (to !in kinds.indices) null else {
                        moved = (kinds - kind).toMutableList().apply { add(to, kind) }
                        to
                    }
                },
                onConfirmMove = {
                    val order = kinds
                    moving = null
                    save { searchOrderText(placeSearchKinds(parseSearchOrder(it.searchOrder), order), searchSectionsOff(it.searchOrder)) }
                },
                onCancelMove = { moving = null; moved = null },
                modifier = Modifier.settingsArrowRoom(scroll).fillMaxSize(),
                scrollState = scroll,
                rowSpacing = NuvioTheme.spacing.sm,
                contentPadding = PaddingValues(start = NuvioTheme.spacing.xxs, end = NuvioTheme.spacing.xxs, bottom = NuvioTheme.spacing.xl),
                useHeaderAwareBringIntoView = true,
                scrollToTopOnEdgeItem = true,
                header = {
                    SettingsDetailHeader(
                        stringResource(R.string.usenet_section_search), stringResource(R.string.search_results_page_desc),
                        Modifier.padding(bottom = NuvioTheme.spacing.md)
                    )
                },
                footer = { if (moving == null) SearchLookRows(model) },
            ) { kind, isMoving, onStartMove, onConfirmMove ->
                val on = kind !in off
                SettingsOrderRow(
                    title = tabName(kind),
                    subtitle = when {
                        !on -> stringResource(R.string.search_results_off)
                        kind == MuiSearchTab.CATALOG -> stringResource(R.string.search_results_from_addons)
                        kind == MuiSearchTab.ON_DEMAND -> stringResource(R.string.search_results_from_provider)
                        else -> null
                    },
                    checked = on,
                    enabled = true,
                    isMoving = isMoving,
                    canMove = kinds.size > 1,
                    actionsEnabled = moving == null || isMoving,
                    canSwitch = !on || kinds.count { it !in off } > 1, // A search of nothing finds nothing
                    moveFocusRequester = handles.getOrPut(kind) { FocusRequester() },
                    onToggle = {
                        save {
                            val now = searchSectionsOff(it.searchOrder)
                            searchOrderText(parseSearchOrder(it.searchOrder), if (kind in now) now - kind else now + kind)
                        }
                    },
                    onStartMove = onStartMove,
                    onConfirmMove = onConfirmMove,
                )
            }
            SettingsVerticalScrollIndicators(state = scroll)
        }
    }
}

/** How the results look and where a search starts: the same settings as in Search's own panel. */
@Composable
private fun SearchLookRows(model: MuiSearchModel) {
    val s = model.settings
    Column(Modifier.fillMaxWidth().padding(top = NuvioTheme.spacing.xl), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        if (MuiSearchTab.LIVE in model.tabs) {
            val start = muiSearchStartTab(LiveTvSearchBridge.GUIDE, s)
            SettingsActionRow(stringResource(R.string.muisearch_opens_guide), null, tabName(start), { model.update { it.copy(searchStartGuide = model.tabs.after(start)) } })
        }
        if (MuiSearchTab.ON_DEMAND in model.tabs) {
            val start = muiSearchStartTab(LiveTvSearchBridge.ON_DEMAND, s)
            SettingsActionRow(stringResource(R.string.muisearch_opens_on_demand), null, tabName(start), { model.update { it.copy(searchStartOnDemand = model.tabs.after(start)) } })
        }
        if (MuiSearchTab.LIVE in model.tabs) {
            SettingsActionRow(
                stringResource(R.string.muisearch_results_look), null, resultsViewName(s.resultsView()),
                { model.update { it.copy(searchResultsView = RESULT_VIEWS.after(it.resultsView())) } }
            )
            SettingsToggleRow(
                stringResource(R.string.iptv_settings_preview_channels_behind_search), stringResource(R.string.iptv_settings_ok_on_a_channel_plays_it_behind_the),
                s.searchPreview, { model.update { it.copy(searchPreview = !it.searchPreview) } }
            )
        }
    }
}
