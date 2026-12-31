package com.nuvio.tv.livetv.mui

import android.app.Application
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.nuvio.tv.livetv.model.ChannelGroup
import com.nuvio.tv.livetv.model.EpgProgram
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.model.LiveUserState
import com.nuvio.tv.livetv.ui.GuidePresentation
import com.nuvio.tv.livetv.ui.LiveTvViewModel
import com.nuvio.tv.ui.theme.NuvioTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The guide's rows build cells for the hours around the visible ones only, and the highlight still reaches any show. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television", application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GuideRowCellsTest {
    @get:Rule val compose = createComposeRule()

    private val hour = 3_600_000L
    private fun show(from: Long, to: Long) = EpgProgram(from * hour, to * hour, "$from")

    @Test fun `only the drawn hours get cells, and the shows the highlight needs`() {
        val shows = (0L until 24L).map { show(it, it + 1) }
        val drawn = 5 * hour + 1..8 * hour - 1
        assertEquals(listOf("5", "6", "7"), guideCellShows(shows, drawn, emptySet(), null).map { it.title })
        assertEquals(listOf("5", "6", "7", "12", "20"), guideCellShows(shows, drawn, setOf(12 * hour), 20 * hour).map { it.title })
        assertEquals(shows, guideCellShows(shows, null, emptySet(), null))
    }

    @Test fun `a show in the drawn hours is not kept twice, so moving along the row leaves the rest of it alone`() {
        val shows = (0L until 24L).map { show(it, it + 1) }
        val drawn = 5 * hour + 1..8 * hour - 1
        assertEquals(emptySet<Long>(), guideKeptShows(shows, drawn, 6 * hour, 7 * hour))
        assertEquals(setOf(12 * hour), guideKeptShows(shows, drawn, 12 * hour, 7 * hour))
        assertEquals(emptySet<Long>(), guideKeptShows(shows, null, 12 * hour, null))
    }

    /** Six channels: a ten-hour show on now, then hourly ones. */
    private fun guide() {
        val now = System.currentTimeMillis()
        val channels = (1..6).map {
            LiveChannel(
                key = "c$it", sourceId = "s", sourceName = "TV", name = "Channel $it", tvgId = null, tvgName = null, logo = null,
                groupId = "g", group = "News", number = it, url = "http://localhost/$it", catchup = null,
            )
        }
        val programs = channels.associate { ch ->
            ch.key to listOf(EpgProgram(now - hour, now + 9 * hour, "Long")) +
                (9L..11L).map { EpgProgram(now + it * hour, now + (it + 1) * hour, "Later $it") }
        }
        val vm = mockk<LiveTvViewModel>(relaxed = true)
        every { vm.settings } returns MutableStateFlow(LiveTvSettings(showPosters = false))
        every { vm.userState } returns MutableStateFlow(LiveUserState())
        every { vm.programs } returns MutableStateFlow(programs)
        every { vm.guidePresentation } returns MutableStateFlow(GuidePresentation())
        every { vm.guideGeneration } returns MutableStateFlow(0)
        every { vm.collapsedPlaylists } returns MutableStateFlow(emptySet())
        every { vm.playlistNames } returns MutableStateFlow(emptyMap())
        compose.setContent {
            NuvioTheme {
                MuiScale {
                    MuiGuide(
                        vm = vm, channels = channels, programs = programs, loadingChannels = false, now = now, use24h = false,
                        playingKey = null, groupTitle = "News", groupId = "g", onWatch = {}, onWatchArchive = {},
                        onChannelMenu = {}, pickedDate = null, previewWidth = 300.dp,
                        groups = listOf(ChannelGroup("g", "News", 6), ChannelGroup("h", "Kids", 0)),
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun press(key: Key) {
        compose.onNode(isFocused()).performKeyInput { pressKey(key) }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    private fun assertOn(title: String) {
        val text = hasText(title, substring = true)
        compose.onNode(isFocused() and (text or hasAnyDescendant(text))).assertExists()
    }

    @Test fun `right reaches a show that starts hours off the screen, and back again`() {
        guide()
        assertOn("Long")
        assertEquals(0, compose.onAllNodesWithText("Later 9").fetchSemanticsNodes().size)
        // The page grows by itself towards a late show; either way the highlight has to land on it.
        press(Key.DirectionRight)
        assertOn("Later 9")
        press(Key.DirectionDown)
        assertOn("Later 9")
        press(Key.DirectionRight)
        assertOn("Later 10")
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        assertOn("Long")
    }
}
