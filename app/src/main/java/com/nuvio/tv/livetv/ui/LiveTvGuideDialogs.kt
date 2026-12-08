package com.nuvio.tv.livetv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.livetv.data.CatchupUrlBuilder
import com.nuvio.tv.livetv.model.ChannelGroup
import com.nuvio.tv.livetv.model.EpgProgram
import com.nuvio.tv.livetv.model.descriptionText
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
internal fun ChannelContextMenu(
    target: MenuTarget,
    channelName: String,
    englishEvent: Boolean,
    isFavorite: Boolean,
    inFavoritesGroup: Boolean,
    now: Long,
    onDismiss: () -> Unit,
    onWatch: () -> Unit,
    onCatchup: (EpgProgram) -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveFavorite: (Int) -> Unit,
    customGroupId: String?,
    onMoveInGroup: (String, Int) -> Unit,
    onRemoveFromGroup: (String) -> Unit,
    onRename: () -> Unit,
    onChangeEpg: () -> Unit,
    onChangeLogo: () -> Unit,
    onRenumber: () -> Unit,
    onHide: () -> Unit,
    canReorder: Boolean,
    onReorder: () -> Unit,
    onCopy: () -> Unit,
    /** Copy several channels of this group to another group at once. */
    onCopyMany: () -> Unit,
    isCopyHere: Boolean,
    onRemoveCopy: () -> Unit,
    onManageVisibility: () -> Unit,
    /** Pick favorites in this group (several at once). */
    onPickFavorites: () -> Unit,
    onHideGroup: () -> Unit,
    onProgramInfo: () -> Unit,
    /** Back from Program info: open with Program info highlighted. */
    focusProgramInfo: Boolean = false,
    streamProgram: EpgProgram?,
    onFindInNuvio: (EpgProgram) -> Unit,
    reminderSet: Boolean = false,
    onRemind: (EpgProgram) -> Unit = {},
    /** "Record" / "Cancel recording" / "Stop recording" / "Save to Recordings", or null. */
    recordLabel: String? = null,
    onRecord: (EpgProgram) -> Unit = {},
    /** "Record series" / "Stop recording series", or null. */
    seriesLabel: String? = null,
    onSeries: (EpgProgram) -> Unit = {},
    /** "Record new episodes only" (offered next to "Record series"). */
    onSeriesNew: (EpgProgram) -> Unit = {},
    /** The show on now can be restarted (catch-up channel). */
    canRestart: Boolean = false,
    restartLabel: String = "Watch from the beginning",
    onRestart: () -> Unit = {},
    /** Record a time you pick (channels with no listings: PPV events…). */
    onScheduleRecording: () -> Unit = {},
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onGuideDisplay: () -> Unit,
    onSettings: () -> Unit
) {
    val first = remember { FocusRequester() }
    val infoItem = remember { FocusRequester() }
    val ch = target.channel
    val program = target.block?.program
    val generated = program?.channelNameSchedule != null
    val canCatchup = program != null && program.stopMs <= now && CatchupUrlBuilder.isAvailable(ch, program, now)
    // The Calendar's bell: follow this show, or put this movie's airing on the Calendar.
    val bell = if (generated) null else com.nuvio.tv.livetv.calendar.rememberLiveBell(program ?: streamProgram, ch)
    LiveDialog(onDismiss = onDismiss, width = 460.dp) {
        LiveText("${ch.number}  $channelName", size = 20.sp, weight = FontWeight.Bold)
        LiveText(ch.group, color = NuvioTheme.colors.TextSecondary, size = 13.sp)
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { MenuHeader("Watch", first = true) }
            item { MenuItem("Watch full screen", Modifier.focusRequester(first), onWatch) }
            item { MenuItem("Add to Multiview", onClick = { com.nuvio.tv.livetv.multiview.MultiviewQueue.addAndAnnounce(ch.key); onDismiss() }) }
            // On now, with catch-up or a recording running: start it over (right under Watch).
            if (!generated && canRestart && (program == null || (now >= program.startMs && now < program.stopMs))) item {
                MenuItem(restartLabel, onClick = onRestart)
            }
            if (canCatchup) item { MenuItem("Play from archive: ${titleMarks(program.titleForGuide(englishEvent)).title}", onClick = { onCatchup(program) }) }
            if (program != null || streamProgram != null) {
                item { MenuHeader("This show") }
                if (program != null) item { MenuItem("Program info", Modifier.focusRequester(infoItem), onClick = onProgramInfo) }
                if (bell != null) item { MenuItem(bell.label, onClick = { bell.toggle(); onDismiss() }) }
                if (streamProgram != null) {
                    item { MenuItem("Find & stream \"${titleMarks(streamProgram.titleForGuide(englishEvent)).title}\" in Nuvio", onClick = { onFindInNuvio(streamProgram) }) }
                }
                // Upcoming show: Remind me (or Cancel reminder), right in the long-press menu.
                if (!generated && program != null && program.startMs > now) item {
                    MenuItem(if (reminderSet) "Cancel reminder" else "Remind me", onClick = { onRemind(program) })
                }
            }
            item { MenuHeader("Record") }
            if (program != null && recordLabel != null) item { MenuItem(recordLabel, onClick = { onRecord(program) }) }
            if (program != null && seriesLabel != null) item { MenuItem(seriesLabel, onClick = { onSeries(program) }) }
            if (program != null && seriesLabel == "Record series") item { MenuItem("Record new episodes only", onClick = { onSeriesNew(program) }) }
            item { MenuItem("Schedule a recording…", onClick = onScheduleRecording) }
            item { MenuHeader("Favorites & groups") }
            item { MenuItem(if (isFavorite) "Remove from favorites" else "Add to favorites", onClick = onToggleFavorite) }
            if (!inFavoritesGroup) item { MenuItem("Pick favorites in this group…", onClick = onPickFavorites) }
            if (isFavorite && inFavoritesGroup) {
                item { MenuItem("Move up in favorites", onClick = { onMoveFavorite(-1) }) }
                item { MenuItem("Move down in favorites", onClick = { onMoveFavorite(1) }) }
            }
            if (customGroupId != null) {
                item { MenuItem("Move up in this group", onClick = { onMoveInGroup(customGroupId, -1) }) }
                item { MenuItem("Move down in this group", onClick = { onMoveInGroup(customGroupId, 1) }) }
                item { MenuItem("Remove from this group", onClick = { onRemoveFromGroup(customGroupId) }) }
            }
            item { MenuItem("Copy to group…", onClick = onCopy) }
            item { MenuItem("Copy several to group…", onClick = onCopyMany) }
            if (isCopyHere) item { MenuItem("Remove copy from this group", onClick = onRemoveCopy) }
            item { MenuHeader("Edit channel") }
            item { MenuItem("Rename channel…", onClick = onRename) }
            item { MenuItem("Change channel number…", onClick = onRenumber) }
            item { MenuItem("Assign EPG…", onClick = onChangeEpg) }
            item { MenuItem("Change logo…", onClick = onChangeLogo) }
            item { MenuHeader("Hide & arrange") }
            item { MenuItem("Hide channel", onClick = onHide) }
            item { MenuItem("Hide group \"${ch.group}\"", onClick = onHideGroup) }
            item { MenuItem("Manage visibility…", onClick = onManageVisibility) }
            if (canReorder) item { MenuItem("Reorder channels…", onClick = onReorder) }
            item { MenuHeader("Guide") }
            item { MenuItem("Update playlists & EPG", onClick = onRefresh) }
            item { MenuItem("Guide display (info panel, preview)…", onClick = onGuideDisplay) }
            item { MenuItem("Live TV settings…", onClick = onSettings) }
        }
    }
    LaunchedEffect(Unit) {
        delay(60)
        val onInfo = focusProgramInfo && program != null
        runCatching { (if (onInfo) infoItem else first).requestFocus() }.onFailure { runCatching { first.requestFocus() } }
    }
}

internal data class TextPrompt(
    val title: String,
    val initial: String,
    val hint: String,
    val numeric: Boolean = false,
    val onConfirm: (String) -> Unit
)

@Composable
internal fun GroupPickerDialog(
    channel: LiveChannel?,
    groups: List<ChannelGroup>,
    onDismiss: () -> Unit,
    onPick: (ChannelGroup) -> Unit,
    onNewGroup: () -> Unit,
    title: String = "Add \"${channel?.name.orEmpty()}\" to…"
) {
    val first = remember { FocusRequester() }
    LiveDialog(onDismiss = onDismiss, width = 460.dp) {
        LiveText(title, size = 20.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { MenuItem("+ New group", Modifier.focusRequester(first), onNewGroup) }
            items(groups, key = { it.id }) { g -> MenuItem(g.title, onClick = { onPick(g) }) }
        }
    }
    LaunchedEffect(Unit) { delay(60); runCatching { first.requestFocus() } }
}

@Composable
internal fun ActionMenuDialog(title: String, actions: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    LiveDialog(onDismiss = onDismiss, width = 420.dp) {
        LiveText(title, size = 20.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            actions.forEachIndexed { i, (label, action) ->
                MenuItem(label, if (i == 0) Modifier.focusRequester(first) else Modifier, action)
            }
        }
    }
    LaunchedEffect(Unit) { delay(60); runCatching { first.requestFocus() } }
}

/** The parts of the guide's info panel that can be switched off (⚙ → Guide display). Saved by these names. */
internal object GuideInfoPart {
    const val CHANNEL = "channel"
    const val TAGS = "tags"
    const val TITLE = "title"
    const val TIME = "time"
    const val LEFT = "left"
    const val CATEGORY = "category"
    const val PROGRESS = "progress"
    const val DESCRIPTION = "description"
}

/** A small heading that groups the items under it in a menu. */
@Composable
internal fun MenuHeader(title: String, first: Boolean = false) {
    LiveText(
        title.uppercase(),
        size = 11.sp,
        weight = FontWeight.Bold,
        color = NuvioTheme.colors.TextTertiary,
        modifier = Modifier.padding(start = 14.dp, top = if (first) 0.dp else 12.dp, bottom = 2.dp)
    )
}

@Composable
internal fun MenuItem(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    LiveFocusRow(modifier = modifier.fillMaxWidth(), onClick = onClick) { f ->
        LiveText(label, color = focusedTextColor(f), size = 16.sp)
    }
}

@Composable
internal fun ProgramInfoDialog(
    target: MenuTarget,
    channelName: String,
    englishEvent: Boolean,
    now: Long,
    use24h: Boolean,
    showEpisode: Boolean = true,
    onDismiss: () -> Unit,
    onFind: (EpgProgram) -> Unit,
    onWatch: () -> Unit,
    onCatchup: (EpgProgram) -> Unit,
    reminderSet: Boolean = false,
    onRemind: (EpgProgram) -> Unit = {},
    recordLabel: String? = null,
    onRecord: (EpgProgram) -> Unit = {},
    canRestart: Boolean = false,
    onRestart: () -> Unit = {}
) {
    val first = remember { FocusRequester() }
    val block = target.block
    val schedule = block?.program?.channelNameSchedule
    val p = if (schedule == null) rememberShowDetails(target.channel.key, block?.program) else block.program
    val infoBell = if (schedule == null) com.nuvio.tv.livetv.calendar.rememberLiveBell(p, target.channel) else null
    val scroll = androidx.compose.foundation.rememberScrollState()
    val scope = rememberCoroutineScope()
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { (16.sp * 1.3f).toPx() } * 3
    LiveDialog(onDismiss = onDismiss, width = 640.dp) {
      Column(Modifier.dpadScrollsText(scroll, scope, stepPx)) {
        LiveText(p?.infoTitleForGuide(englishEvent) ?: channelName, size = 24.sp, weight = FontWeight.Bold, maxLines = 2)
        Spacer(Modifier.height(6.dp))
        if (block != null) {
            val meta = listOfNotNull(
                "${target.channel.number}  $channelName",
                rememberGuideDayLabels().dayClock(block.startMs, now, use24h) + " – " + formatClock(block.stopMs, use24h),
                p?.episode?.takeIf { showEpisode }, p?.category, schedule?.let { channelNameScheduleLabel(it) }
            ).joinToString("  ·  ")
            LiveText(meta, color = NuvioTheme.colors.TextSecondary, size = 14.sp, maxLines = 2)
        }
        Spacer(Modifier.height(12.dp))
        // The whole description, read with Up/Down (Left/Right still move between the buttons).
        ReadableDescription(p?.descriptionText?.takeIf { it.isNotBlank() } ?: "No description available.", scroll, size = 16.sp, maxLines = 12)
        Spacer(Modifier.height(18.dp))
        // Scrolls sideways if the buttons don't all fit.
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            val live = schedule == null && block != null && now >= block.startMs && now < block.stopMs
            val archive = p != null && p.stopMs <= now && CatchupUrlBuilder.isAvailable(target.channel, p, now)
            val upcoming = schedule == null && p != null && block != null && block.startMs > now
            // For a show that hasn't started, streaming it through Nuvio is the main action.
            if (upcoming) {
                LiveFocusRow(modifier = Modifier.focusRequester(first), onClick = { onFind(p) }) { f ->
                    LiveText("Find & stream in Nuvio", color = focusedTextColor(f))
                }
            }
            when {
                live -> LiveFocusRow(modifier = Modifier.focusRequester(first), onClick = onWatch) { f -> LiveText("Watch", color = focusedTextColor(f)) }
                archive -> LiveFocusRow(modifier = Modifier.focusRequester(first), onClick = { onCatchup(p) }) { f -> LiveText("Play from archive", color = focusedTextColor(f)) }
                upcoming -> LiveFocusRow(onClick = onWatch) { f -> LiveText("Watch channel now", color = focusedTextColor(f)) }
                else -> LiveFocusRow(modifier = Modifier.focusRequester(first), onClick = onWatch) { f -> LiveText("Watch channel now", color = focusedTextColor(f)) }
            }
            if (schedule == null && p != null && !upcoming) {
                LiveFocusRow(onClick = { onFind(p) }) { f -> LiveText("Find & stream in Nuvio", color = focusedTextColor(f)) }
            }
            // On now, on a catch-up channel: start it over.
            if (schedule == null && p != null && now >= p.startMs && now < p.stopMs && canRestart) {
                LiveFocusRow(onClick = onRestart) { f -> LiveText("Watch from the beginning", color = focusedTextColor(f)) }
            }
            // Reminders: a message a minute before it starts, wherever you are in Nuvio.
            if (p != null && upcoming) {
                LiveFocusRow(onClick = { onRemind(p) }) { f ->
                    LiveText(if (reminderSet) "Cancel reminder" else "Remind me", color = focusedTextColor(f))
                }
            }
            if (p != null && recordLabel != null) {
                LiveFocusRow(onClick = { onRecord(p) }) { f -> LiveText(recordLabel, color = focusedTextColor(f)) }
            }
            // The Calendar's bell (follow this show / put this movie on the Calendar).
            infoBell?.let { b ->
                LiveFocusRow(onClick = b.toggle) { f ->
                    androidx.tv.material3.Icon(
                        if (b.on) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                        contentDescription = null, tint = focusedTextColor(f), modifier = Modifier.size(16.dp)
                    )
                    LiveText(if (b.on) (if (b.isMovie) "On your Calendar" else "Bell on") else "Bell", color = focusedTextColor(f))
                }
            }
            LiveFocusRow(onClick = onDismiss) { f -> LiveText("Close", color = focusedTextColor(f)) }
        }
      }
    }
    LaunchedEffect(Unit) { delay(60); runCatching { first.requestFocus() } }
}

@Composable
internal fun SearchDialog(initial: String, onDismiss: () -> Unit, onSearch: (String) -> Unit, onShows: ((String) -> Unit)? = null) {
    if (onShows == null) {
        TextInputDialog(
            title = "Search channels",
            initial = initial,
            hint = "Channel name or number",
            confirmLabel = "Search",
            onDismiss = onDismiss,
            onConfirm = onSearch
        )
        return
    }
    var text by remember { mutableStateOf(initial) }
    val fieldFocus = remember { FocusRequester() }
    LiveDialog(onDismiss = onDismiss) {
        LiveText("Search", size = 20.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LiveTextField(value = text, onValueChange = { text = it }, hint = "Channel, number or show", focusRequester = fieldFocus, onDone = { onSearch(text) })
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveFocusRow(onClick = { onSearch(text) }) { f -> LiveText("Channels", color = focusedTextColor(f)) }
            LiveFocusRow(onClick = { if (text.trim().length >= 2) onShows(text.trim()) }) { f -> LiveText("Shows in the guide", color = focusedTextColor(f)) }
            LiveFocusRow(onClick = onDismiss) { f -> LiveText(androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.action_cancel), color = focusedTextColor(f)) }
        }
    }
    LaunchedEffect(Unit) { delay(80); runCatching { fieldFocus.requestFocus() } }
}

/**
 * Every airing of the shows matching [query] in the guide (catch-up and past kept, now, and the
 * days ahead), soonest first. OK opens the show's Information (watch, replay, reminder, record).
 */
@Composable
internal fun GuideShowResults(
    query: String,
    viewModel: LiveTvViewModel,
    channels: List<LiveChannel>,
    now: Long,
    use24h: Boolean,
    onPick: (LiveChannel, EpgProgram) -> Unit,
    onDismiss: () -> Unit
) {
    val dayLabels = rememberGuideDayLabels()
    var results by remember(query) { mutableStateOf<List<Pair<LiveChannel, EpgProgram>>?>(null) }
    LaunchedEffect(query, channels) {
        results = runCatching { viewModel.searchGuideAirings(query, channels, System.currentTimeMillis()) }.getOrDefault(emptyList())
    }
    val firstFocus = remember { FocusRequester() }
    LiveDialog(onDismiss = onDismiss, width = 680.dp) {
        LiveText("Shows matching \u201C$query\u201D", size = 20.sp, weight = FontWeight.Bold, maxLines = 2)
        Spacer(Modifier.height(10.dp))
        val list = results
        when {
            list == null -> LiveText("Searching the guide\u2026", color = NuvioTheme.colors.TextSecondary)
            list.isEmpty() -> LiveText("Nothing in the guide by that name", color = NuvioTheme.colors.TextSecondary)
            else -> androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(list.size) { i ->
                    val (ch, p) = list[i]
                    val tag = when {
                        now >= p.startMs && now < p.stopMs -> "ON NOW"
                        p.stopMs <= now && CatchupUrlBuilder.isAvailable(ch, p, now) -> "REPLAY"
                        else -> null
                    }
                    LiveFocusRow(
                        modifier = if (i == 0) Modifier.focusRequester(firstFocus) else Modifier,
                        onClick = { onPick(ch, p) }
                    ) { f ->
                        Column(Modifier.weight(1f)) {
                            LiveText(p.title, color = focusedTextColor(f), weight = FontWeight.SemiBold)
                            LiveText(
                                ch.name + " \u00B7 " + dayLabels.dayClock(p.startMs, now, use24h) + " \u2013 " + formatClock(p.stopMs, use24h),
                                color = focusedSecondaryTextColor(f), size = 13.sp
                            )
                        }
                        if (tag != null) LiveText(tag, color = focusedSecondaryTextColor(f), size = 12.sp, weight = FontWeight.Bold)
                    }
                }
            }
        }
        if (list != null && list.size >= 150) {
            Spacer(Modifier.height(6.dp))
            LiveText("Showing the first 150: type more of the name to narrow it down", color = NuvioTheme.colors.TextTertiary, size = 12.sp)
        }
    }
    LaunchedEffect(results) { if (!results.isNullOrEmpty()) { delay(80); runCatching { firstFocus.requestFocus() } } }
}

@Composable
internal fun TextInputDialog(
    title: String,
    initial: String,
    hint: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    numeric: Boolean = false
) {
    var text by remember { mutableStateOf(initial) }
    val fieldFocus = remember { FocusRequester() }
    LiveDialog(onDismiss = onDismiss) {
        LiveText(title, size = 20.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LiveTextField(value = text, onValueChange = { text = it }, hint = hint, focusRequester = fieldFocus, numeric = numeric, onDone = { onConfirm(text) })
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveFocusRow(onClick = { onConfirm(text) }) { f -> LiveText(confirmLabel, color = focusedTextColor(f)) }
            LiveFocusRow(onClick = onDismiss) { f -> LiveText(androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.action_cancel), color = focusedTextColor(f)) }
        }
    }
    LaunchedEffect(Unit) { delay(80); runCatching { fieldFocus.requestFocus() } }
}

@Composable
internal fun LiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    focusRequester: FocusRequester? = null,
    password: Boolean = false,
    numeric: Boolean = false,
    onDone: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(NuvioTheme.colors.Field)
            .border(2.dp, if (focused) NuvioTheme.colors.FocusRing else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) LiveText(hint, color = NuvioTheme.colors.TextTertiary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = NuvioTheme.colors.TextPrimary, fontSize = 16.sp),
            cursorBrush = SolidColor(NuvioTheme.colors.FocusRing),
            visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
                keyboardType = if (numeric) androidx.compose.ui.text.input.KeyboardType.Number
                else androidx.compose.ui.text.input.KeyboardType.Text
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { focused = it.isFocused }
        )
    }
}
