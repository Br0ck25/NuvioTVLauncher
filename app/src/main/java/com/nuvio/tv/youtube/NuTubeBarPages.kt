package com.nuvio.tv.youtube

import androidx.compose.runtime.key
import com.nuvio.tv.mobile.rememberIsCompact
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.mobile.AppBarPages
import com.nuvio.tv.mobile.AppMark
import com.nuvio.tv.mobile.AppPage
import com.nuvio.tv.ui.navigation.Screen

/** nuTube's pages in a phone's bar: Home, Search and Library. Its other tabs are chips at the top of its page. */
@Composable
internal fun NuTubeBarPages(state: YtUiState, search: NuTubeSearchState, onTab: (YtTab) -> Unit) {
    val searching = search.expanded || state.search != null
    AppBarPages(Screen.YouTube.route, Icons.Default.PlayArrow, listOf(
        AppPage(stringResource(R.string.nutube_tab_home), Icons.Default.Home, !searching && state.tab == YtTab.HOME, AppMark.CORNER),
        AppPage(stringResource(R.string.nav_search), Icons.Default.Search, searching, AppMark.LENS),
        AppPage(stringResource(R.string.library_title), Icons.Default.VideoLibrary, !searching && state.tab == YtTab.LIBRARY),
    )) { place -> when (place) { 0 -> onTab(YtTab.HOME); 1 -> search.open(); else -> onTab(YtTab.LIBRARY) } }
}

/** Which of the Library's lists ([LIBRARY_LISTS]) is open, whole. */
@Composable
internal fun YtUiState.openList(): YtYours? = if (tab != YtTab.LIBRARY || subTitle == null) null else LIBRARY_LISTS.firstOrNull { stringResource(it.titleRes) == subTitle }

/** The chips at the top of nuTube while the bar has its pages: its other [tabs], or on Library its lists. */
@Composable
internal fun NuTubeChips(state: YtUiState, tabs: List<YtTab>, onTab: (YtTab) -> Unit, onHold: (YtTab) -> Unit, onList: (YtYours) -> Unit) {
    val list = state.openList()
    if (state.tab != YtTab.LIBRARY) tabs.forEach { tab -> key(tab) { TabChip(tab.label(), selected = state.tab == tab, onLongClick = { onHold(tab) }) { onTab(tab) } } }
    else if (state.signedIn) LIBRARY_LISTS.forEach { key(it) { TabChip(stringResource(it.titleRes), selected = it == list) { onList(it) } } }
}

/** A tab's name: Subscriptions is "Subs" on a phone. */
@Composable
internal fun YtTab.label(): String = stringResource(if (this == YtTab.SUBSCRIPTIONS && rememberIsCompact()) R.string.nutube_tab_subs else titleRes)
