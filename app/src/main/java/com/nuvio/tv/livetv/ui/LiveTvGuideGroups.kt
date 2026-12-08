package com.nuvio.tv.livetv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.livetv.model.ChannelGroup
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@Composable
internal fun GroupColumn(
    width: Dp,
    groups: List<ChannelGroup>,
    selectedId: String,
    showCounts: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    focusRequester: FocusRequester,
    onFocusGroup: (ChannelGroup) -> Unit,
    onSelect: (ChannelGroup) -> Unit,
    onGroupMenu: (ChannelGroup) -> Unit,
    onRight: () -> Unit,
    /** Left at the top of the list opens the playlist column (when there is more than one playlist). */
    playlistsAvailable: Boolean = false,
    onLeft: () -> Unit = {},
    /** Lets the info bar's buttons send Down to the Search button. */
    searchFocusRequester: FocusRequester? = null,
    playlistNames: Map<String, String> = emptyMap(),
    collapsed: Set<String> = emptySet(),
    onToggleCollapse: (String) -> Unit = {},
    /** Playlists whose heading has a menu when OK is held. */
    menuPlaylists: Set<String> = emptySet(),
    onPlaylistMenu: (String) -> Unit = {},
    reorderingId: String? = null,
    /** Reorder groups is open (with or without a group in hand). */
    reorderMode: Boolean = reorderingId != null,
    /** With no group in hand: the group to keep highlighted (after a move to the top or bottom). */
    reorderFocusId: String? = null,
    onReorderOk: (String) -> Unit = {},
    onReorderTick: (String) -> Unit = {},
    /** Left (true) / Right (false): to the top / bottom; the highlighted group's id. */
    onReorderEnds: (Boolean, String?) -> Unit = { _, _ -> },
    onReorderMove: (Int) -> Unit = {},
    onReorderDone: () -> Unit = {},
    /** Non-null while managing group visibility: the groups set to hidden. */
    hiddenPending: Set<String>? = null,
    /** With several playlists, show each playlist's groups under its own heading (setting). */
    showPlaylistHeadings: Boolean = false,
    onToggleGroupVisible: (String) -> Unit = {},
    onHideAllGroups: () -> Unit = {},
    onShowAllGroups: () -> Unit = {},
    onVisibilityDone: () -> Unit = {},
    /** Height of a group tile: the same as a channel tile, so the two lists line up. */
    tileHeight: Dp = 32.dp
) {
    var focusedGroupId by remember { mutableStateOf<String?>(null) }
    // The row (group id, or "header:<playlist>") that has focus, and whether Search has it.
    var focusedKey by remember { mutableStateOf<String?>(null) }
    var searchFocused by remember { mutableStateOf(false) }
    val stepping = remember { BooleanArray(1) }
    val stepScope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    // The rows of the list below, in order (what Up / Down step through).
    val listed = groups.filter { it.id != ChannelGroup.SEARCH }
    // Favorite groups sit at the top, outside their playlist's heading.
    val sources = listed.mapNotNull { it.section }.distinct()
    val sectioned = showPlaylistHeadings && !reorderMode && hiddenPending == null && listed.mapNotNull { it.sourceId }.distinct().size > 1
    val rowKeys: List<String> = if (!sectioned) listed.map { it.id } else buildList {
        listed.filter { it.section == null }.forEach { add(it.id) }
        sources.forEach { src ->
            add("header:$src")
            if (src !in collapsed) listed.filter { it.section == src }.forEach { add(it.id) }
        }
    }
    val hasSearch = searchFocusRequester != null && groups.any { it.id == ChannelGroup.SEARCH }
    // One focus requester per row, so the row number below can put the highlight on any row.
    val rowRequesters = remember { HashMap<String, FocusRequester>() }
    fun requesterFor(key: String): FocusRequester = rowRequesters.getOrPut(key) { FocusRequester() }
    /**
     * Up / Down through the groups, exactly the way the channel list does it (`moveRow`): the
     * list keeps its own row number, one press moves it one row, the list is moved by whole rows
     * only when that row isn't wholly on screen (`ensureRowVisible`), and the highlight is then
     * put on that row. At the end of the list it simply stops. Up from the first group goes to
     * Search; a held Up stops on Search and goes no further until pressed again.
     */
    fun stepGroup(e: androidx.compose.ui.input.key.KeyEvent): Boolean {
        val down = e.key == Key.DirectionDown
        if (searchFocused) return if (down) false else e.nativeKeyEvent.repeatCount > 0
        val at = focusedKey?.let { rowKeys.indexOf(it) } ?: -1
        if (at < 0) return false
        val to = at + if (down) 1 else -1
        if (to < 0) return false // the first group: Up goes on to Search
        if (to > rowKeys.lastIndex) return true // the end of the list
        if (stepping[0]) return true
        val dir = if (down) androidx.compose.ui.focus.FocusDirection.Down else androidx.compose.ui.focus.FocusDirection.Up
        fun focusRow() {
            if (runCatching { requesterFor(rowKeys[to]).requestFocus() }.isFailure) focusManager.moveFocus(dir)
        }
        val info = listState.layoutInfo
        val full = info.visibleItemsInfo.filter { it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset }
        val first = full.firstOrNull()?.index
        val last = full.lastOrNull()?.index
        // The row number moves at once, so a quick second press carries on from here.
        focusedKey = rowKeys[to]
        if (first != null && last != null && to in first..last) {
            focusRow() // wholly on screen already: just the highlight moves, nothing scrolls
            return true
        }
        stepping[0] = true
        stepScope.launch {
            try {
                if (first == null || last == null || to < first) listState.scrollToItem(to)
                else listState.scrollToItem((to - (last - first)).coerceAtLeast(0))
                androidx.compose.runtime.withFrameNanos { }
                focusRow()
            } finally {
                stepping[0] = false
            }
        }
        return true
    }
    // OK held down in Reorder groups (a tick, not a pick): its release is swallowed.
    var okHeld by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(width)
            .padding(end = 8.dp, bottom = 12.dp)
            .onPreviewKeyEvent { e ->
                if (hiddenPending != null) {
                    // Manage visibility: OK toggles, Left hides all, Right shows all, Back saves.
                    val isOk = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                    return@onPreviewKeyEvent when {
                        isOk && e.type == KeyEventType.KeyUp -> { focusedGroupId?.let(onToggleGroupVisible); true }
                        isOk -> true
                        e.type != KeyEventType.KeyDown -> e.key == Key.Back || e.key == Key.DirectionLeft || e.key == Key.DirectionRight
                        e.key == Key.DirectionLeft -> { onHideAllGroups(); true }
                        e.key == Key.DirectionRight -> { onShowAllGroups(); true }
                        e.key == Key.Back -> { onVisibilityDone(); true }
                        e.key == Key.DirectionUp || e.key == Key.DirectionDown -> stepGroup(e)
                        else -> false
                    }
                }
                if (reorderMode) {
                    // Reorder groups. A group in hand: Up/Down move it. Otherwise Up/Down choose.
                    // Left / Right: to the top / bottom. OK: pick up / put down. Hold OK: tick
                    // several to move together. Back: save.
                    val isOk = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                    if (isOk) {
                        if (e.type == KeyEventType.KeyDown) {
                            if (e.nativeKeyEvent.repeatCount == 1) { okHeld = true; focusedGroupId?.let(onReorderTick) }
                        } else if (e.type == KeyEventType.KeyUp) {
                            if (!okHeld) (reorderingId ?: focusedGroupId)?.let(onReorderOk)
                            okHeld = false
                        }
                        return@onPreviewKeyEvent true
                    }
                    if (e.type == KeyEventType.KeyDown) when (e.key) {
                        Key.DirectionUp -> if (reorderingId != null) { onReorderMove(-1); return@onPreviewKeyEvent true } else return@onPreviewKeyEvent stepGroup(e)
                        Key.DirectionDown -> if (reorderingId != null) { onReorderMove(1); return@onPreviewKeyEvent true } else return@onPreviewKeyEvent stepGroup(e)
                        Key.DirectionLeft -> { onReorderEnds(true, focusedGroupId); return@onPreviewKeyEvent true }
                        Key.DirectionRight -> { onReorderEnds(false, focusedGroupId); return@onPreviewKeyEvent true }
                        Key.Back -> { onReorderDone(); return@onPreviewKeyEvent true }
                        else -> Unit
                    }
                    return@onPreviewKeyEvent e.key == Key.Back || e.key == Key.DirectionLeft || e.key == Key.DirectionRight ||
                        (reorderingId != null && (e.key == Key.DirectionUp || e.key == Key.DirectionDown))
                }
                // Left at the top of the list (Search, or the first group) opens the playlist column.
                // Lower down, Left is left to the list's own jump back up to the top.
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft && playlistsAvailable &&
                    (searchFocused || (!hasSearch && focusedKey == rowKeys.firstOrNull()))
                ) {
                    if (e.nativeKeyEvent.repeatCount == 0) onLeft()
                    true
                } else if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight) {
                    onRight(); true
                } else if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionUp || e.key == Key.DirectionDown)) {
                    stepGroup(e)
                } else false
            }
            // Left from a group further down: back up to Search at the top (one more Left opens
            // Nuvio's menu, as before).
            .leftJumpsToTop(
                atTop = { searchFocused || (!hasSearch && focusedKey == rowKeys.firstOrNull()) },
                toTop = {
                    stepScope.launch {
                        runCatching { listState.scrollToItem(0) }
                        androidx.compose.runtime.withFrameNanos { }
                        val toSearch = hasSearch && runCatching { searchFocusRequester.requestFocus() }.isSuccess
                        if (!toSearch) rowKeys.firstOrNull()?.let { k ->
                            focusedKey = k
                            runCatching { requesterFor(k).requestFocus() }
                        }
                    }
                }
            )
    ) {
        // Search sits above the groups (it opens Nuvio's search), in the row beside the timeline.
        groups.firstOrNull { it.id == ChannelGroup.SEARCH }?.let { searchGroup ->
            GroupSearchButton(
                modifier = Modifier.padding(bottom = 4.dp).then(if (searchFocusRequester != null) Modifier.focusRequester(searchFocusRequester) else Modifier),
                onFocusChange = { searchFocused = it },
                onClick = { onSelect(searchGroup) }
            )
        }
        // With more than one playlist, each playlist's groups sit under its own heading,
        // which folds away when selected. (Not while reordering: that's one plain list.)
        // The app's own scrolling for a highlighted item (it slides the list so the highlight
        // sits part-way down the screen) is switched off here: it moved the group list by part
        // of a row on every press, half-hiding tiles and putting them out of line with the
        // channels. The list is moved only by `stepGroup` / the code above, in whole rows,
        // exactly like the channel list.
        @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides NoBringIntoView
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Each channel row has 2dp above its tile: the same here, so the lines run straight across.
            verticalArrangement = Arrangement.spacedBy(4.dp),
            // Room for one more row at the end, so the list can always line up with the channels.
            contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp + tileHeight + 4.dp)
        ) {
            fun groupItem(g: ChannelGroup) {
                item(key = g.id) {
                    val selected = g.id == selectedId
                    val moving = g.id == reorderingId
                    val requester = when {
                        reorderingId != null -> moving
                        reorderMode -> g.id == (reorderFocusId ?: selectedId)
                        hiddenPending != null ->
                            g.id == (if (groups.any { it.id == selectedId }) selectedId else groups.firstOrNull()?.id)
                        else -> selected
                    }
                    GroupItem(
                        tileHeight = tileHeight,
                        group = g,
                        selected = selected || moving,
                        showCount = showCounts,
                        moving = moving,
                        visible = hiddenPending?.let { g.id !in it },
                        modifier = Modifier.focusRequester(requesterFor(g.id))
                            .then(if (requester) Modifier.focusRequester(focusRequester) else Modifier),
                        onFocused = {
                            focusedGroupId = g.id
                            focusedKey = g.id
                            if (!reorderMode && hiddenPending == null) onFocusGroup(g)
                        },
                        onClick = { if (hiddenPending != null) onToggleGroupVisible(g.id) else onSelect(g) },
                        onLongClick = if (g.special) null else ({ onGroupMenu(g) })
                    )
                }
            }
            if (!sectioned) {
                listed.forEach { groupItem(it) }
            } else {
                listed.filter { it.section == null }.forEach { groupItem(it) }
                sources.forEach { src ->
                    val inSource = listed.filter { it.section == src }
                    val isCollapsed = src in collapsed
                    item(key = "header:$src") {
                        PlaylistHeader(
                            name = playlistNames[src] ?: "Playlist",
                            groupCount = inSource.size,
                            collapsed = isCollapsed,
                            // Folded, but its group is the one showing: keep a way back to it.
                            containsSelected = inSource.any { it.id == selectedId },
                            onFocused = { focusedKey = "header:$src" },
                            focusRequester = requesterFor("header:$src"),
                            onClick = { onToggleCollapse(src) },
                            onLongClick = if (src in menuPlaylists) ({ onPlaylistMenu(src) }) else null
                        )
                    }
                    if (!isCollapsed) inSource.forEach { groupItem(it) }
                }
            }
        }
        }
    }
}

/** Never scrolls a list to show the highlighted item; the list's own code does that, in whole rows. */
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private object NoBringIntoView : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/**
 * Where a group sits in the group list, counted the way [GroupColumn] lays it out: with
 * playlist headings (and more than one playlist), each heading is a row of its own and a folded
 * playlist's groups aren't listed.
 */
internal fun groupListIndex(groups: List<ChannelGroup>, id: String, headings: Boolean, collapsed: Set<String>): Int {
    val listed = groups.filter { it.id != ChannelGroup.SEARCH }
    val sources = listed.mapNotNull { it.section }.distinct()
    if (!headings || listed.mapNotNull { it.sourceId }.distinct().size <= 1) return listed.indexOfFirst { it.id == id }
    var i = 0
    for (g in listed) if (g.section == null) { if (g.id == id) return i; i++ }
    for (src in sources) {
        i++ // the playlist's heading
        if (src in collapsed) continue
        for (g in listed) if (g.section == src) { if (g.id == id) return i; i++ }
    }
    return -1
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlaylistHeader(
    name: String,
    groupCount: Int,
    collapsed: Boolean,
    containsSelected: Boolean,
    onFocused: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val colors = liveCellColors(focused = focused, idle = Color.Transparent, idleText = NuvioTheme.colors.Secondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .height(32.dp)
            .clip(shape)
            .background(colors.background)
            .border(2.dp, colors.border, shape)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiveText(if (collapsed) "▸" else "▾", color = colors.text, size = gsp(13f), modifier = Modifier.width(16.dp))
        LiveText(
            name.uppercase(),
            color = colors.text,
            size = gsp(12f),
            weight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            marquee = focused
        )
        LiveText(
            if (collapsed && containsSelected) "•" else "$groupCount",
            color = if (focused) colors.text else NuvioTheme.colors.TextTertiary,
            size = gsp(11f)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun GroupSearchButton(modifier: Modifier, onFocusChange: (Boolean) -> Unit = {}, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(liveCorner())
    val colors = liveCellColors(focused = focused, idle = guideSurface(), idleText = NuvioTheme.colors.TextPrimary)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(gdp(30f))
            .clip(shape)
            .background(colors.background)
            .border(if (focused) 2.dp else 1.dp, if (focused) colors.border else NuvioTheme.colors.Border, shape)
            .onFocusChanged { focused = it.isFocused; onFocusChange(it.isFocused) }
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = colors.text, modifier = Modifier.size(gdp(16f)))
        Spacer(Modifier.width(8.dp))
        LiveText("Search", color = colors.text, size = gsp(13f), weight = FontWeight.Medium)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun GroupItem(
    tileHeight: Dp = 32.dp,
    group: ChannelGroup,
    selected: Boolean,
    showCount: Boolean,
    moving: Boolean = false,
    visible: Boolean? = null,
    modifier: Modifier,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(liveCorner())
    // Tiles like the channel rows; the group on screen is tinted, with a thin accent outline.
    val colors = liveCellColors(
        focused = focused,
        idle = if (selected) NuvioTheme.colors.FocusBackground else guideSurface(),
        idleText = if (selected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(tileHeight)
            .clip(shape)
            .background(colors.background)
            .border(
                if (focused) 2.dp else 1.dp,
                when {
                    focused -> colors.border
                    selected -> NuvioTheme.colors.Secondary.copy(alpha = 0.8f)
                    else -> GuideGlassEdge
                },
                shape
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))
        LiveText(
            group.title,
            modifier = Modifier.weight(1f),
            color = colors.text,
            size = gsp(14f),
            weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            marquee = focused
        )
        if (visible != null) {
            Icon(
                imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = if (visible) "Shown" else "Hidden",
                tint = when {
                    focused -> colors.text.copy(alpha = if (visible) 1f else 0.6f)
                    visible -> NuvioTheme.colors.Secondary
                    else -> NuvioTheme.colors.TextTertiary
                },
                modifier = Modifier.size(gdp(16f))
            )
        } else if (group.locked) {
            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = focusedSecondaryTextColor(focused), modifier = Modifier.size(gdp(14f)))
        } else if (moving) {
            LiveText("⇅", color = colors.text, size = gsp(16f), weight = FontWeight.Bold)
        } else {
            // A favorite group's star, beside its count.
            if (group.favorite) {
                Icon(
                    Icons.Default.Star, contentDescription = null,
                    tint = if (focused) colors.text else NuvioTheme.colors.Secondary,
                    modifier = Modifier.size(gdp(14f))
                )
            }
            if (showCount && group.id != ChannelGroup.SEARCH) {
                if (group.favorite) Spacer(Modifier.width(6.dp))
                LiveText(group.count.toString(), color = focusedSecondaryTextColor(focused), size = gsp(12f))
            }
        }
    }
}

// ==================================================================== dialogs

/**
 * The playlist column, left of the groups: "All playlists" then one tile per playlist.
 * Picking a row narrows the groups beside it; Favorites and Recently watched stay global.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun PlaylistColumn(
    width: Dp,
    tileHeight: Dp,
    playlists: List<Pair<String, String>>,
    selectedPlaylistId: String?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    focusTick: Int,
    onSelect: (String?) -> Unit,
    onClose: () -> Unit
) {
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requesterFor(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }
    val keys = remember(playlists) { listOf("all") + playlists.map { it.first } }
    // A playlist that has gone selects nothing; All playlists is the fallback.
    val selectedKey = selectedPlaylistId?.takeIf { id -> playlists.any { it.first == id } } ?: "all"
    // Left from the groups brings the highlight here: scroll the picked row in, then focus it.
    // Keyed on the open/focus request only, so picking another playlist does not yank the list
    // back to the top while the highlight is already there.
    LaunchedEffect(focusTick) {
        if (focusTick <= 0) return@LaunchedEffect
        runCatching { listState.scrollToItem(keys.indexOf(selectedKey).coerceAtLeast(0)) }
        for (attempt in 0 until 6) {
            if (runCatching { requesterFor(selectedKey).requestFocus() }.isSuccess) break
            delay(30)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(width)
            .padding(end = 8.dp, bottom = 12.dp)
            .onPreviewKeyEvent { e ->
                when {
                    // Right returns to the groups. Left is left alone, so at the column's edge the
                    // hidden host menu opens. Back folds the column.
                    e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight -> { onClose(); true }
                    e.type == KeyEventType.KeyDown && e.key == Key.Back -> { onClose(); true }
                    else -> false
                }
            }
    ) {
        LiveText(
            androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.iptv_guide_playlists_section),
            color = NuvioTheme.colors.TextTertiary,
            size = gsp(11f),
            weight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp, top = 2.dp, bottom = 6.dp)
        )
        // Normal focus movement, with the list's own bring-into-view: every row can simply scroll
        // into view.
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp + tileHeight + 4.dp)
        ) {
            item(key = "all") {
                PlaylistItem(
                    name = androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.iptv_guide_all_playlists),
                    selected = selectedPlaylistId == null,
                    tileHeight = tileHeight,
                    modifier = Modifier.focusRequester(requesterFor("all")),
                    onClick = { onSelect(null) }
                )
            }
            items(playlists, key = { it.first }) { playlist ->
                PlaylistItem(
                    name = playlist.second,
                    selected = selectedPlaylistId == playlist.first,
                    tileHeight = tileHeight,
                    modifier = Modifier.focusRequester(requesterFor(playlist.first)),
                    onClick = { onSelect(playlist.first) }
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlaylistItem(
    name: String,
    selected: Boolean,
    tileHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(liveCorner())
    val colors = liveCellColors(
        focused = focused,
        idle = if (selected) NuvioTheme.colors.FocusBackground else guideSurface(),
        idleText = if (selected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(tileHeight)
            .clip(shape)
            .background(colors.background)
            .border(
                if (focused) 2.dp else 1.dp,
                when {
                    focused -> colors.border
                    selected -> NuvioTheme.colors.Secondary.copy(alpha = 0.8f)
                    else -> GuideGlassEdge
                },
                shape
            )
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))
        LiveText(
            name,
            modifier = Modifier.weight(1f),
            color = colors.text,
            size = gsp(14f),
            weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            marquee = focused
        )
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = if (focused) colors.text else NuvioTheme.colors.Secondary,
                modifier = Modifier.size(gdp(14f))
            )
        }
    }
}
