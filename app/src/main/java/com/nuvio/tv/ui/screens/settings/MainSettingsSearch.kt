package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.focus.onFocusChanged
import com.nuvio.tv.mobile.runsUnderTop
import com.nuvio.tv.mobile.underTop
import com.nuvio.tv.mobile.overList
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import com.nuvio.tv.mobile.rememberIsMobileView
import com.nuvio.tv.ui.screens.account.InputField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

internal data class SettingsSearchDestination(
    val category: SettingsCategory,
    val section: String? = null,
    val livePage: LiveTvPage? = null,
    /** A folded card of the page, opened on the way in. */
    val card: String? = null,
)

internal data class SettingsSearchResult(
    val category: SettingsCategory,
    val title: String,
    val breadcrumb: String,
    val description: String = "",
    val destination: SettingsSearchDestination? = null,
    /** The title of the row to land on while this setting has none on the page: the one that opens it or turns it on. */
    val fallback: String? = null,
)

internal class SettingsSearchJump(val destination: SettingsSearchDestination, val title: String, val fallback: String? = null) {
    /** The setting's own row isn't on the page: its [fallback] is. */
    var useFallback by mutableStateOf(false)
    /** A list looks through its rows for the setting, and decides when to settle for the [fallback]. */
    var listLooks = false
    var placed by mutableStateOf(false)
    var landed by mutableStateOf(false)
}

internal val LocalSettingsSearchJump = staticCompositionLocalOf<SettingsSearchJump?> { null }

/** The row last highlighted on the open page of Settings: back from a page that it opened, focus returns to it. */
internal class SettingsPlace(var category: SettingsCategory? = null, var title: String = "") {
    companion object {
        val Saver = listSaver<SettingsPlace, String>(
            save = { listOf(it.category?.name.orEmpty(), it.title) },
            restore = { (category, title) -> SettingsPlace(SettingsCategory.entries.firstOrNull { it.name == category }, title) }
        )
    }
}

/** Told the title of each row that gets the highlight. */
internal val LocalSettingsPlace = staticCompositionLocalOf<((String) -> Unit)?> { null }

/** Some settings screens compose options by card. Visit each card at most once, stopping at the row. */
@Composable
internal fun rememberSettingsSearchListState(initialIndex: Int = 0): LazyListState {
    val state = rememberLazyListState(initialIndex)
    val jump = LocalSettingsSearchJump.current
    if (jump != null) {
        remember(jump) { jump.listLooks = true }
        LaunchedEffect(jump, state) {
            snapshotFlow { state.layoutInfo.totalItemsCount }.first { it > 0 }
            val originalIndex = state.firstVisibleItemIndex
            val originalOffset = state.firstVisibleItemScrollOffset
            suspend fun lookThrough() {
                if (state.firstVisibleItemIndex != 0 && !jump.placed) state.scrollToItem(0)
                val count = state.layoutInfo.totalItemsCount
                var next = 0
                while (!jump.placed && next < count) {
                    withFrameNanos { }
                    if (jump.placed) break
                    val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: next
                    next = maxOf(next, last) + 1
                    if (next < count) state.scrollToItem(next)
                }
            }
            lookThrough()
            if (!jump.placed) {
                delay(FALLBACK_AFTER_MS) // What the page reads from storage can bring the row
                lookThrough()
            }
            if (!jump.placed && jump.fallback != null) {
                jump.useFallback = true
                lookThrough()
            }
            if (!jump.placed) state.scrollToItem(originalIndex, originalOffset)
        }
    }
    return state
}

/**
 * Lets Search, and the way back from a page the row opened, land on the row by its [title]. A dimmed row can't have the
 * highlight: the row above it gets it, which is the one that turns it on.
 */
@Composable
internal fun Modifier.settingsSearchTarget(title: String, enabled: Boolean): Modifier {
    val atRow = LocalSettingsPlace.current
    val row = if (atRow == null) this else this.onFocusChanged { if (it.hasFocus) atRow(title) }
    val jump = LocalSettingsSearchJump.current
    if (jump == null || (jump.title != title && jump.fallback != title)) return row
    val wanted = jump.title == title || jump.useFallback
    val focus = remember { FocusRequester() }
    val scroll = remember { BringIntoViewRequester() }
    val focusManager = LocalFocusManager.current
    var placed by remember(jump) { mutableStateOf(false) }
    LaunchedEffect(jump, placed, wanted) {
        if (!placed || jump.landed) return@LaunchedEffect
        if (!wanted) {
            // A page without a list has all its rows there by now.
            delay(FALLBACK_AFTER_MS)
            if (!jump.placed && !jump.listLooks) jump.useFallback = true
        } else {
            scroll.bringIntoView()
            focus.requestFocusAfterFrames()
            if (!enabled && !focusManager.moveFocus(FocusDirection.Up)) focusManager.moveFocus(FocusDirection.Down)
            jump.landed = true
        }
    }
    val stop = if (!enabled && wanted && !jump.landed) Modifier.focusable() else Modifier // theme-check: ok: only to leave it from
    return row.focusRequester(focus).then(stop).bringIntoViewRequester(scroll).onGloballyPositioned {
        placed = true
        if (wanted) jump.placed = true
    }
}

/** How long the setting's own row has to show on a page, before the one it falls back on is used. */
private const val FALLBACK_AFTER_MS = 300L

/**
 * The settings found for what is typed in the rail's [SettingsSearchField]. A phone has no rail, so there the box is on
 * the page. [focusIndex]: the result [initialFocusRequester] goes to, the one last opened when coming back from it.
 */
@Composable
internal fun MainSettingsSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SettingsSearchResult>,
    focusIndex: Int,
    initialFocusRequester: FocusRequester,
    onResult: (Int) -> Unit,
) {
    val list = rememberLazyListState(focusIndex)
    val title = stringResource(R.string.main_settings_search_title)
    val phone = rememberIsMobileView()
    LaunchedEffect(query) { list.scrollToItem(focusIndex) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        SettingsDetailHeader(title = title, subtitle = stringResource(R.string.main_settings_search_hint))
        if (phone) InputField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = title,
            imeAction = ImeAction.Done,
            modifier = Modifier.overList().fillMaxWidth().focusRequester(initialFocusRequester)
        )
        if (query.isNotBlank() && results.isEmpty()) SettingsNote(stringResource(R.string.main_settings_search_empty))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().runsUnderTop(list),
            state = list,
            contentPadding = underTop(list, PaddingValues(bottom = 18.dp)),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
        ) {
            itemsIndexed(results) { index, result ->
                SettingsActionRow(
                    title = result.title,
                    subtitle = result.breadcrumb.ifBlank { result.description },
                    onClick = { onResult(index) },
                    modifier = if (index == focusIndex && !phone) Modifier.focusRequester(initialFocusRequester) else Modifier
                )
            }
        }
    }
}

internal fun findSettings(catalogue: List<SettingsSearchResult>, query: String): List<SettingsSearchResult> {
    val normalizedQuery = query.trim().lowercase()
    if (normalizedQuery.isEmpty()) return emptyList()
    val words = normalizedQuery.split(Regex("\\s+"))
    return catalogue.mapNotNull { entry ->
        val title = entry.title.lowercase()
        val context = "${entry.breadcrumb} ${entry.description}".lowercase()
        val rank = when {
            title == normalizedQuery -> 0
            title.startsWith(normalizedQuery) -> 1
            words.all(title::contains) -> 2
            words.all { it in title || it in context } -> 3
            else -> return@mapNotNull null
        }
        entry to rank
    }.sortedWith(compareBy({ it.second }, { it.first.title }, { it.first.breadcrumb }))
        .map { it.first }
}
