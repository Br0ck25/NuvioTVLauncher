package com.nuvio.tv.livetv.multiview

import android.app.Application
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import com.nuvio.tv.ui.testing.LONG_NAME
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MultiviewVideosPickerTest {
    @get:Rule val compose = createComposeRule()

    private val film = PaneVideo(PaneVideo.Kind.TITLE, "tt1", LONG_NAME, line = "1999", type = "movie")
    private val clip = PaneVideo.nuTube("abc", "A Short Clip", "Someone", null)
    private val videos = MultiviewVideos(
        groups = listOf(MultiviewGroup("watching", "Continue Watching", 1), MultiviewGroup("nutube", "nuTube", 1)),
        results = emptyList(), searching = false, onSearch = {}, lists = mapOf("watching" to listOf(film), "nutube" to listOf(clip)), found = emptyList(),
    )
    private var tab by mutableStateOf(MultiviewTab.VIDEOS)
    private var picked: String? = null

    private fun settle() = repeat(6) { compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }
    private fun press(key: Key) { compose.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }; settle() }

    private fun show(videos: MultiviewVideos = this.videos) {
        asTelevision()
        compose.setContent {
            NuvioTheme {
                MultiviewChannelPicker(
                    state = MultiviewState(), paneId = 0, dockRight = true, optionsSource = emptyList(), channelGroups = emptyList(),
                    channelsIn = { emptyList() }, group = null, onGroup = {}, tab = tab, onTab = { tab = it }, videos = videos, rows = emptyList(),
                    filters = emptyList(), filterKey = null, onFilter = {}, loadingGames = false, selectedEventId = null, hideScores = false,
                    onGame = { false }, onPlayGame = { false }, onStream = { _, _ -> }, onGameInfo = {}, startGameId = null, panelBackground = "darker",
                    nowOn = { emptyMap() }, onSelect = { picked = it.key }, onClear = {}, onRetry = {}, onMakePrimary = null, onClose = {},
                )
            }
        }
        settle()
    }

    @Test
    fun `OK opens a group and plays what is under it`() {
        show()
        compose.onNodeWithText("Continue Watching").assertIsDisplayed()
        press(Key.DirectionCenter)
        compose.onNodeWithText(LONG_NAME).assertIsDisplayed()
        press(Key.DirectionDown); press(Key.DirectionCenter)
        assertEquals(film.key, picked)
        assertEquals(film, videos.video(film.key))
        compose.assertNothingCutOff { settle() }
    }

    @Test
    fun `with nothing to list it says what belongs here`() {
        show(MultiviewVideos(emptyList(), emptyList(), false, {}, emptyMap(), emptyList()))
        compose.onNodeWithText("Search finds everything else", substring = true).assertIsDisplayed()
        compose.assertNothingCutOff { settle() }
    }

    @Test
    fun `a video with the sound has buttons to pause and move, a channel has none`() {
        asTelevision()
        var pane by mutableStateOf(MultiviewPaneState(0, channelKey = film.key, isSteerable = true))
        var moved = 0L
        var paused = 0
        compose.setContent { NuvioTheme { Row { MultiviewSteerButtons(pane, { paused++ }, { moved += it }) } } }
        compose.onNodeWithContentDescription("Fast Forward").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("Pause").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(10_000L to 1, moved to paused)
        pane = pane.copy(isPaused = true)
        compose.onNodeWithContentDescription("Play").assertIsDisplayed()
        pane = pane.copy(isSteerable = false)
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
    }

    @Test
    fun `media keys steer, other keys do not`() {
        assertEquals(0L, multiviewSteerKey(Key.MediaPlayPause))
        assertEquals(-10_000L, multiviewSteerKey(Key.MediaRewind))
        assertNull(multiviewSteerKey(Key.DirectionLeft))
    }
}
