package com.nuvio.tv.ui.screens.home

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.SportsFollows
import com.nuvio.tv.livetv.sports.SportsRepository
import com.nuvio.tv.livetv.sports.TeamLogo
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Launcher: your followed teams' score in Home's top bar, in Now Playing's spot (HomeTopBarPlayingSlot). A live game
 * (several rotate), otherwise yesterday's or today's final, or a game later today. OK opens the game in Sports;
 * holding OK hides it.
 */

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface HomeSportsEntryPoint {
    fun sportsRepository(): SportsRepository
}

/** The Settings → Launcher switch (on by default) and the games dismissed with a held OK. */
object HomeSportsScores {
    private const val PREFS = "launcher_home_sports"
    private const val KEY_ON = "card_on_home"
    private const val KEY_DISMISSED = "dismissed"
    private const val KEEP_DISMISSED = 40

    @Volatile private var loaded = false
    private val _on = MutableStateFlow(true)
    private val _dismissed = MutableStateFlow<List<String>>(emptyList())

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val p = prefs(context)
            _on.value = p.getBoolean(KEY_ON, true)
            _dismissed.value = p.getString(KEY_DISMISSED, "").orEmpty().split(',').filter { it.isNotBlank() }
            loaded = true
        }
    }

    fun enabled(context: Context): StateFlow<Boolean> { load(context); return _on.asStateFlow() }

    fun setEnabled(context: Context, on: Boolean) {
        load(context)
        _on.value = on
        prefs(context).edit().putBoolean(KEY_ON, on).apply()
    }

    internal fun dismissed(context: Context): StateFlow<List<String>> { load(context); return _dismissed.asStateFlow() }

    internal fun dismiss(context: Context, eventId: String) {
        load(context)
        val list = (_dismissed.value - eventId + eventId).takeLast(KEEP_DISMISSED)
        _dismissed.value = list
        prefs(context).edit().putString(KEY_DISMISSED, list.joinToString(",")).apply()
    }
}

/** The key a held OK hides: the game in its current state, so a hidden upcoming game still shows once it's live. */
internal fun homeDismissKey(ev: SportsEvent) = "${ev.id}:${ev.state.name}"

/**
 * Live games of a followed team (newest first). Otherwise one game: a final from yesterday or today, or (once that's
 * hidden) a game later today. Nothing further back or ahead, so the spot stays clear most of the time.
 * Team games only: two sides.
 */
internal fun pickHomeGames(
    events: List<SportsEvent>,
    follows: SportsFollows,
    dismissed: Collection<String>,
    now: Long = System.currentTimeMillis()
): List<SportsEvent> {
    val mine = events.filter { ev ->
        ev.away != null && ev.home != null && homeDismissKey(ev) !in dismissed &&
            ev.sides.any { follows.followsTeam(ev.leagueId, it.team.id) }
    }
    val live = mine.filter { it.state == GameState.LIVE }.sortedByDescending { it.startMs }
    if (live.isNotEmpty()) return live
    val today = dayStart(now, 0)
    val lastFinal = mine.filter { it.state == GameState.POST && it.hasScore && it.startMs >= dayStart(now, -1) && it.startMs < dayStart(now, 1) }
        .maxByOrNull { it.startMs }
    val laterToday = mine.filter { it.state == GameState.PRE && it.startMs >= today && it.startMs < dayStart(now, 1) }
        .minByOrNull { it.startMs }
    return listOfNotNull(lastFinal ?: laterToday)
}

/** Midnight (local time) [days] from the day of [now]. */
private fun dayStart(now: Long, days: Int): Long = java.util.Calendar.getInstance().apply {
    timeInMillis = now
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
    add(java.util.Calendar.DAY_OF_YEAR, days)
}.timeInMillis

/** What the card shows now, and a count that goes up when a live game's score changes (that game then shows). */
internal class HomeSportsState(val game: SportsEvent?, val scoreChanges: Int)

@Composable
internal fun rememberHomeSportsState(): HomeSportsState {
    val context = LocalContext.current
    val repo = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, HomeSportsEntryPoint::class.java).sportsRepository()
    }
    val on by remember { HomeSportsScores.enabled(context) }.collectAsStateWithLifecycle()
    val dismissed by remember { HomeSportsScores.dismissed(context) }.collectAsStateWithLifecycle()
    val events by repo.events.collectAsStateWithLifecycle()
    val follows by repo.follows.collectAsStateWithLifecycle()
    // Which day it is, so yesterday's final drops off after midnight even with no new scores.
    var day by remember { mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
        }
    }
    val games = remember(on, events, follows, dismissed, day) {
        if (!on || follows.teams.isEmpty()) emptyList() else pickHomeGames(events, follows, dismissed)
    }

    // Several live games take turns.
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(games.map { it.id }) {
        index = 0
        while (games.size > 1) {
            delay(ROTATE_MS)
            index = (index + 1) % games.size
        }
    }

    // A live score change: count it and put that game on the card.
    var changes by remember { mutableIntStateOf(0) }
    val lastScores = remember { HashMap<String, String>() }
    LaunchedEffect(games) {
        for ((i, g) in games.withIndex()) {
            if (g.state != GameState.LIVE) continue
            val now = scoreLine(g)
            val before = lastScores.put(g.id, now)
            if (before != null && before != now) {
                index = i
                changes++
            }
        }
    }

    // Scores update every 10 s instead of 30 s while a live game is on the card and Home is on screen.
    if (games.any { it.state == GameState.LIVE }) {
        LifecycleStartEffect(repo) {
            repo.setViewing(true)
            onStopOrDispose { repo.setViewing(false) }
        }
    }
    return HomeSportsState(games.getOrNull(index.coerceIn(0, (games.size - 1).coerceAtLeast(0))), changes)
}

private const val ROTATE_MS = 8_000L

private fun scoreLine(ev: SportsEvent) = "${ev.away?.score}-${ev.home?.score}"

/** The card: both teams' logos and scores, and Live with the clock (red) or Final. */
@Composable
internal fun HomeSportsCardBody(
    ev: SportsEvent,
    focusRequester: FocusRequester,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val away = ev.away ?: return
    val home = ev.home ?: return
    val live = ev.state == GameState.LIVE
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), RoundedCornerShape(10.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NowPlayingCardButton(
            onClick = onOpen,
            onLongClick = onDismiss,
            modifier = Modifier.fillMaxHeight().focusRequester(focusRequester)
        ) {
            Row(
                modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val upcoming = ev.state == GameState.PRE
                TeamLogo(away.team, 20.dp)
                ScoreText(if (upcoming) away.team.abbr else "${away.team.abbr} ${away.score.orEmpty()}", away.winner && !live)
                Text(if (upcoming) "@" else "–", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                ScoreText(if (upcoming) home.team.abbr else "${home.score.orEmpty()} ${home.team.abbr}", home.winner && !live)
                TeamLogo(home.team, 20.dp)
                Text(
                    text = if (upcoming) {
                        startText(LocalContext.current, ev)
                    } else if (live) {
                        listOfNotNull(stringResource(R.string.launcher_home_sports_live), ev.status?.takeIf { it.isNotBlank() })
                            .joinToString(" · ")
                    } else {
                        ev.status?.takeIf { it.isNotBlank() } ?: stringResource(R.string.launcher_home_sports_final)
                    },
                    color = if (live) Color(0xFFFF5A5A) else Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}

/** The start time ("7:00 PM"): upcoming games on the card are always today. */
private fun startText(context: Context, ev: SportsEvent): String =
    if (!ev.hasTime) "" else android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(ev.startMs))

@Composable
private fun ScoreText(text: String, winner: Boolean) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = if (winner) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1
    )
}
