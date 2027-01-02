package com.nuvio.tv.livetv.home

import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.SportsSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Days Ahead of a Sports row: how far its next games may be, when none is on now. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HomeRowDaysAheadTest {
    private val today = LocalDate.of(2027, 1, 4)
    private fun at(day: Int, hour: Int) =
        today.plusDays(day.toLong()).atTime(LocalTime.of(hour, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun event(id: String, start: Long, state: GameState = GameState.PRE) =
        SportsEvent(id, "football/nfl", start, true, state, id, null, null, null, null)

    private fun shown(days: Int, events: List<SportsEvent>) =
        homeRowFallbackEvents(events, SportsSettings(), HomeLiveRow.sports().copy(daysAhead = days), at(0, 18)).map { it.id }

    @Test fun `only games up to the end of the last day`() {
        val events = listOf(event("tonight", at(0, 23)), event("tomorrow", at(1, 23)), event("third", at(3, 12)), event("sixth", at(6, 12)), event("later", at(9, 12)))
        assertEquals(listOf("tonight"), shown(0, events))
        assertEquals(listOf("tonight", "tomorrow"), shown(1, events))
        assertEquals(listOf("tonight", "tomorrow", "third"), shown(3, events))
        assertEquals(listOf("tonight", "tomorrow", "third", "sixth"), shown(HomeLiveRow.DAYS_AHEAD, events))
        assertEquals("nothing today: the row goes", emptyList<String>(), shown(0, events.drop(1)))
    }

    @Test fun `it is kept with the row, and rows from before look a week ahead`() {
        val row = HomeLiveRow.sports().copy(daysAhead = 0)
        assertEquals(listOf(row), HomeLiveRow.decode(HomeLiveRow.encode(listOf(row))))
        assertEquals(7, HomeLiveRow.decode("""[{"id":"a","kind":"sports"}]""").single().daysAhead)
    }
}
