package com.nuvio.tv.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.Side
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.SportsWatchGame
import com.nuvio.tv.livetv.sports.TeamInfo
import com.nuvio.tv.livetv.ui.homePosterCardStyle
import com.nuvio.tv.ui.screens.search.SportsSearchCards
import com.nuvio.tv.ui.testing.EveryScreen
import com.nuvio.tv.ui.theme.NuvioTheme

/** The games a search found: one live, one coming with a long name, one that is a while off. */
class SportsSearchRowTest : EveryScreen("sports in search") {
    private val start = 1_800_000_000_000L

    private fun side(name: String, color: Long, home: Boolean) =
        Side(TeamInfo(LEAGUE, name, name, name, name.take(3).uppercase(), null, color, null, null), "21", "10-4", false, home)

    private fun game(id: String, state: GameState, away: String, home: String) = SportsWatchGame(
        SportsEvent(id, LEAGUE, start, true, state, "$away at $home", null, if (state == GameState.LIVE) "3rd · 4:12" else null, side(away, 0xFFD50A0A, false), side(home, 0xFF5A1414, true)), emptyList()
    )

    @Composable override fun Page() {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = NuvioTheme.spacing.lg)) {
            SportsSearchCards(
                listOf(game("live", GameState.LIVE, "Comets", "Harbor"), game("soon", GameState.PRE, "Wolverhampton Wanderers", "Brighton & Hove Albion"), game("later", GameState.PRE, "Bills", "Jets")),
                remember { FocusRequester() }, null, homePosterCardStyle(126, 12.dp), use24h = false, hideScores = false, reminders = setOf("later"), onOpen = {}, onInfo = {}
            )
        }
    }
}

/** One that is not in the list: a real league brings its logo from the internet, some runs in time for the picture and some not. */
private const val LEAGUE = "football/made-up"
