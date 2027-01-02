package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.dp
import com.nuvio.tv.livetv.model.EpgProgram
import com.nuvio.tv.livetv.mui.MuiPickerChannel
import com.nuvio.tv.livetv.mui.MuiPickerGame
import com.nuvio.tv.livetv.mui.MuiPickerGroup
import com.nuvio.tv.livetv.mui.MuiPickerHead
import com.nuvio.tv.livetv.mui.MuiPickerOption
import com.nuvio.tv.livetv.mui.MuiPickerStream
import com.nuvio.tv.livetv.sports.ChannelMatch
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.Sport
import com.nuvio.tv.livetv.sports.SportsCatalog
import com.nuvio.tv.livetv.sports.displayStatus
import com.nuvio.tv.livetv.sports.SportsWatchGame

/** A playlist's heading: its name and how many groups it has, with a fold arrow; OK folds it shut or open. */
@Composable
internal fun PickerHeadRow(name: String, count: Int, collapsed: Boolean, selected: Boolean, active: Boolean, onClick: () -> Unit) {
    MuiPickerHead(name, count, collapsed, selected && active, onClick)
}

/** One choice in a game's long-press menu. */
@Composable
internal fun PickerOptionRow(title: String, subtitle: String, selected: Boolean, active: Boolean, onClick: () -> Unit) {
    MuiPickerOption(title, subtitle, selected && active, onClick)
}

/** One stream of a game: its channel's logo and name, the picture quality and source, and what it is. */
@Composable
internal fun PickerStreamRow(
    match: ChannelMatch,
    selected: Boolean,
    active: Boolean,
    playing: Boolean,
    best: Boolean,
    onClick: () -> Unit,
) {
    MuiPickerStream(
        logo = match.channel.logo,
        name = match.channel.name,
        sub = listOfNotNull(match.quality?.takeIf { it.isNotBlank() }, match.channel.sourceName.takeIf { it.isNotBlank() }).joinToString(" · "),
        tag = if (playing) stringResource(R.string.iptv_search_tag_playing) else if (best) stringResource(R.string.iptv_calendar_tag_best_match) else null,
        tagAccent = playing,
        on = selected && active,
        onClick = onClick,
    )
}

/** One channel row, like overlay mode's: number, logo, name, what's on now (accent) and its progress. */
@Composable
internal fun PickerChannelRow(
    option: MultiviewChannelOption,
    logo: String?,
    show: EpgProgram?,
    now: Long,
    selected: Boolean,
    active: Boolean,
    playingHere: Boolean,
    otherPane: Int?,
    onClick: () -> Unit,
    /** Extra space on the left: a channel shown under its group. */
    indent: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val use24h = com.nuvio.tv.livetv.ui.LiveClock.use24h
    val inPane = playingHere || otherPane != null
    MuiPickerChannel(
        number = if (option.line == null) option.number.toString() else null,
        logo = option.picture ?: logo,
        title = option.title,
        line = when {
            playingHere -> stringResource(R.string.iptv_multiview_playing_here)
            otherPane != null -> stringResource(R.string.mmv_playing_in_pane, otherPane + 1)
            option.line != null -> option.line
            show != null -> show.title + " · " + multiviewShowTimes(show, use24h)
            else -> stringResource(R.string.iptv_guide_no_program_info)
        },
        lineAccent = inPane,
        progress = show?.progress(now),
        playingHere = playingHere,
        tint = inPane,
        on = selected && active,
        indent = indent,
        onClick = onClick,
    )
}

@Composable
internal fun PickerGroupRow(title: String, count: Int, isOpen: Boolean, selected: Boolean, active: Boolean, onClick: () -> Unit) {
    MuiPickerGroup(title, count, isOpen, selected && active, onClick)
}

/**
 * A game in the Modern look: its title, then the status with the best stream (or the pane it plays in),
 * and the score. Same click and hold as the classic card; the cursor is drawn by the list.
 */
@Composable
internal fun PickerGameRow(
    game: SportsWatchGame,
    selected: Boolean,
    paneChannelKeys: List<String?>,
    focusedPane: Int,
    hideScores: Boolean,
    on: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val event = game.event
    val sport = SportsCatalog.league(event.leagueId)?.sport ?: Sport.OTHER
    val sides = event.ordered(sport)
    val streams = game.channels.distinctBy { it.channel.key }
    val assigned = paneChannelKeys.indices.filter { pane -> streams.any { it.channel.key == paneChannelKeys[pane] } }
    val best = streams.firstOrNull { it.channel.key == paneChannelKeys.getOrNull(focusedPane) } ?: streams.firstOrNull()
    val status = when (event.state) {
        GameState.LIVE -> if (!hideScores && event.hasScore) displayStatus(context, event) ?: stringResource(R.string.iptv_sports_status_live) else stringResource(R.string.iptv_sports_status_live)
        GameState.PRE -> stringResource(R.string.iptv_sports_status_starting_soon)
        GameState.POST -> if (hideScores) stringResource(R.string.iptv_sports_status_ended) else displayStatus(context, event) ?: stringResource(R.string.iptv_sports_status_final)
        GameState.OFF -> displayStatus(context, event) ?: stringResource(R.string.iptv_sports_status_unavailable)
    }
    val streamLine = when {
        assigned.isNotEmpty() -> stringResource(R.string.mmv_game_playing_in_pane, assigned.first() + 1)
        best == null -> stringResource(R.string.mmv_no_channel)
        streams.size > 1 -> stringResource(R.string.mmv_best_streams, best.channel.name, streams.size)
        else -> stringResource(R.string.mmv_best_stream, best.channel.name)
    }
    MuiPickerGame(
        title = event.title,
        line = "$status · $streamLine",
        score = if (event.hasScore && !hideScores) sides.joinToString(" – ") { it.score.orEmpty() } else null,
        tint = selected || assigned.isNotEmpty(),
        on = on,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
