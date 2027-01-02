package com.nuvio.tv.ui.screens.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.core.util.normalizeForMatching
import com.nuvio.tv.livetv.home.HomeSportsCard
import com.nuvio.tv.livetv.mui.SportsArtworkPositions
import com.nuvio.tv.livetv.mui.rememberCardDates
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.Side
import com.nuvio.tv.livetv.sports.SportsCatalog
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.SportsSettings
import com.nuvio.tv.livetv.sports.SportsWatchGame
import com.nuvio.tv.livetv.sports.SportsWatchPolicy
import com.nuvio.tv.livetv.sports.SportsWatchViewModel
import com.nuvio.tv.livetv.ui.SearchResultsRow
import com.nuvio.tv.ui.components.PosterCardStyle
import kotlinx.coroutines.delay

private const val ROW_LIMIT = 30
private const val CLOCK_MS = 30_000L

/** Shorter words than this only match a whole word ("la" finds LA Lakers, not Atlanta or Lazio). */
private const val START_LENGTH = 3

/** What stands between two teams in a search ("BYU vs Georgia"). */
private val BETWEEN_TEAMS = setOf("vs", "v", "at", "and", "versus")

/**
 * The games [query] names, by a team, a league or both teams of a matchup: live first, then the coming ones, soonest
 * first. Only leagues that are switched on in Sports.
 */
internal fun searchGames(query: String, events: List<SportsEvent>, settings: SportsSettings, now: Long): List<SportsEvent> {
    val all = query.normalizeForMatching().split(' ').filter { it.isNotEmpty() }
    val words = all.filter { it !in BETWEEN_TEAMS }.ifEmpty { all }
    if (words.isEmpty()) return emptyList()
    val leagues = HashMap<String, Set<String>>()
    return events.asSequence()
        .filter { !SportsCatalog.takenOff(it.leagueId, settings) }
        .filter { SportsWatchPolicy.liveEvent(it, now) || (it.state == GameState.PRE && it.startMs > now) }
        .filter { ev ->
            val names = leagues.getOrPut(ev.leagueId) { SportsCatalog.league(ev.leagueId)?.let { wordsOf(it.name, it.short) }.orEmpty() } +
                wordsOf(ev.title) + ev.away.names() + ev.home.names()
            words.all { word -> names.any { if (word.length < START_LENGTH) it == word else it.startsWith(word) } }
        }
        .distinctBy { it.id }
        .sortedWith(compareBy<SportsEvent> { if (it.state == GameState.LIVE) 0 else 1 }.thenBy { it.startMs }.thenBy { it.id })
        .take(ROW_LIMIT)
        .toList()
}

private fun Side?.names(): Set<String> = this?.team?.let { wordsOf(it.name, it.fullName, it.abbr, it.location) }.orEmpty()

private fun wordsOf(vararg texts: String?): Set<String> =
    texts.filterNotNull().flatMapTo(HashSet()) { it.normalizeForMatching().split(' ') }

/** Sports' matches for [query], with the channel each is on; its scores stay fresh while they are on screen. */
@Composable
internal fun rememberSportsSearch(query: String, enabled: Boolean): AppSearchResults<SportsWatchGame> {
    if (!enabled || query.length < MIN_SEARCH_QUERY_LENGTH) return remember { AppSearchResults() }
    val viewModel: SportsWatchViewModel = hiltViewModel()
    DisposableEffect(viewModel) {
        val lease = viewModel.acquireViewing()
        onDispose { lease.close() }
    }
    val events by viewModel.events.collectAsStateWithLifecycle()
    val watchable by viewModel.games.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val now by rememberClock()
    val found = remember(query, events, settings, now) { searchGames(query, events, settings, now) }
    val rows = remember(found, watchable) {
        val channels = watchable.associate { it.event.id to it.channels }
        found.map { SportsWatchGame(it, channels[it.id].orEmpty()) }
    }
    return AppSearchResults(rows, searching = busy && events.isEmpty())
}

@Composable
private fun rememberClock() = produceState(System.currentTimeMillis()) {
    while (true) {
        delay(CLOCK_MS)
        value = System.currentTimeMillis()
    }
}

/** The games a search found. OK does what it does on the Sports page ([onOpen]), hold OK opens the game's page ([onInfo]). */
@Composable
internal fun SportsSearchRow(
    games: List<SportsWatchGame>,
    entryFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    posterCardStyle: PosterCardStyle,
    use24h: Boolean,
    onOpen: (String) -> Unit,
    onInfo: (String) -> Unit
) {
    val viewModel: SportsWatchViewModel = hiltViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()
    val reminders = remember(follows) { follows.reminders.mapTo(HashSet()) { it.eventId } }
    SportsSearchCards(games, entryFocusRequester, upFocusRequester, posterCardStyle, use24h, settings.hideScores, reminders, onOpen, onInfo)
}

@Composable
internal fun SportsSearchCards(
    games: List<SportsWatchGame>,
    entryFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    posterCardStyle: PosterCardStyle,
    use24h: Boolean,
    hideScores: Boolean,
    reminders: Set<String>,
    onOpen: (String) -> Unit,
    onInfo: (String) -> Unit
) {
    val now by rememberClock()
    val dates = rememberCardDates(now)
    val artwork = remember { SportsArtworkPositions() }
    SearchResultsRow(title = stringResource(R.string.remote_screen_sports)) {
        itemsIndexed(games, key = { _, game -> game.event.id }) { index, game ->
            Box(Modifier.searchRowFocus(0, index, entryFocusRequester, upFocusRequester)) {
                HomeSportsCard(
                    game = game, width = 224.dp, height = 126.dp, corner = posterCardStyle.cornerRadius, dates = dates, artwork = artwork,
                    use24h = use24h, hideScores = hideScores, playing = false, reminded = game.event.id in reminders,
                    onLongClick = {
                        com.nuvio.tv.launcher.PipWindow.swallowHeldOk() // Letting go mustn't press something on the page it opens
                        onInfo(game.event.id)
                    },
                    onClick = { onOpen(game.event.id) }
                )
            }
        }
    }
}
