package com.nuvio.tv.ui.screens.search

import com.nuvio.tv.livetv.mui.MuiSearchTab
import com.nuvio.tv.livetv.mui.tabsFor
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.Side
import com.nuvio.tv.livetv.sports.SportsCatalog
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.SportsSettings
import com.nuvio.tv.livetv.sports.TeamInfo
import com.nuvio.tv.livetv.ui.parseSearchOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which games a search finds (issue 159), and where their row goes. */
class SearchGamesTest {
    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private val nfl = SportsCatalog.leagues.first { it.name == "NFL" }.id
    private val college = SportsCatalog.leagues.first { it.schoolNames }.id

    private fun side(league: String, name: String, full: String, abbr: String, place: String, home: Boolean) =
        Side(TeamInfo(league, abbr, name, full, abbr, place, null, null, null), null, null, false, home)

    private fun game(id: String, league: String, away: Side, home: Side, state: GameState = GameState.PRE, inHours: Int = 5) =
        SportsEvent(id, league, now + inHours * hour, true, state, "${away.team.name} at ${home.team.name}", null, null, away, home)

    private val byu = game("byu", college, side(college, "BYU", "BYU Cougars", "BYU", "BYU", false), side(college, "Georgia", "Georgia Bulldogs", "UGA", "Georgia", true), inHours = 30)
    private val georgia = game("uga", college, side(college, "Georgia", "Georgia Bulldogs", "UGA", "Georgia", false), side(college, "Texas", "Texas Longhorns", "TEX", "Texas", true), inHours = 60)
    private val rams = game("rams", nfl, side(nfl, "Rams", "Los Angeles Rams", "LAR", "Los Angeles", false), side(nfl, "Falcons", "Atlanta Falcons", "ATL", "Atlanta", true), GameState.LIVE, inHours = -1)
    private val bills = game("bills", nfl, side(nfl, "Bills", "Buffalo Bills", "BUF", "Buffalo", false), side(nfl, "Jets", "New York Jets", "NYJ", "New York", true), inHours = 2)
    private val over = game("over", nfl, side(nfl, "Bills", "Buffalo Bills", "BUF", "Buffalo", false), side(nfl, "Jets", "New York Jets", "NYJ", "New York", true), GameState.POST, inHours = -30)
    private val all = listOf(georgia, over, bills, byu, rams)

    private fun find(query: String, settings: SportsSettings = SportsSettings()) = searchGames(query, all, settings, now).map { it.id }

    @Test fun `a matchup finds that game, however it is written`() {
        listOf("BYU Georgia", "byu vs georgia", "Georgia v. BYU", "BYU at Georgia", "byu geo").forEach { assertEquals(it, listOf("byu"), find(it)) }
    }

    @Test fun `a team finds its games, soonest first, by any of its names`() {
        assertEquals(listOf("byu", "uga"), find("georgia"))
        assertEquals(listOf("bills"), find("Buffalo Bills"))
        assertEquals(listOf("bills"), find("nyj"))
    }

    @Test fun `a league finds its games, live ones first, and no finished ones`() = assertEquals(listOf("rams", "bills"), find("nfl"))

    @Test fun `two letters only match a whole word`() {
        assertEquals(emptyList<String>(), find("bu"))
        assertEquals(listOf("rams"), find("los"))
    }

    @Test fun `a movie's name finds nothing`() = assertEquals(emptyList<String>(), find("The Godfather"))

    @Test fun `a league that was taken off stays out`() =
        assertEquals(emptyList<String>(), find("nfl", SportsSettings(hiddenLeagues = setOf(nfl))))

    @Test fun `an order saved before Sports was there gets it after Live TV`() {
        assertEquals(listOf("live", "sports", "ondemand", "catalog"), parseSearchOrder("live,ondemand,catalog"))
        assertEquals(listOf("catalog", "live", "sports", "ondemand"), parseSearchOrder("catalog,live,ondemand"))
        assertEquals(listOf("sports", "catalog", "live", "ondemand"), parseSearchOrder("sports,catalog,live,ondemand"))
        assertEquals(listOf("live", "sports", "ondemand", "catalog"), parseSearchOrder(null))
    }

    @Test fun `the Sports filter is there while Sports is in use`() {
        assertTrue(MuiSearchTab.SPORTS in tabsFor(LiveTvSettings(), sports = true))
        assertFalse(MuiSearchTab.SPORTS in tabsFor(LiveTvSettings(), sports = false))
    }
}
