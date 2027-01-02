package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import com.nuvio.tv.domain.model.ExperienceMode
import com.nuvio.tv.domain.model.SettingsUiStyle
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.launcher.SettingsCategoryLaunch
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.livetv.data.LiveTvRepository
import com.nuvio.tv.livetv.data.pagesWithNothingToSet
import com.nuvio.tv.livetv.thumbs.SeekThumbSettings
import com.nuvio.tv.livetv.ui.HomeCardSizeEntryPoint
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.testing.assertNothingCutOff
import dagger.hilt.internal.GeneratedComponent
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import io.mockk.every

/** Settings with the remote: the search box in the rail, and where focus lands on each page. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = SettingsTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @After fun reset() {
        SettingsCategoryLaunch.pending.value = null
        SettingsCategoryLaunch.pendingSection = null
        SettingsCategoryLaunch.pendingPiece = null
    }

    private fun open(at: SettingsCategory, harness: SettingsScreenHarness = SettingsScreenHarness(), section: PlaybackSection? = null) {
        SettingsCategoryLaunch.pendingSection = section
        SettingsCategoryLaunch.pending.value = at
        compose.setContent { harness.Content() }
        compose.waitForIdle()
    }

    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private val box = hasContentDescription("Search Settings")

    /** Settings with the remote on the rail's search box. */
    private fun openOnSearch(harness: SettingsScreenHarness = SettingsScreenHarness(), pressesToRail: Int = 4) {
        open(SettingsCategory.APPEARANCE, harness)
        press(Key.DirectionUp) // any key: the page Settings was opened at no longer holds focus
        repeat(pressesToRail) { press(Key.DirectionLeft) } // past the swatches into the rail, which lands on the open section
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNode(box).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNode(box).assertIsFocused()
    }

    @Test fun `search is typed in the rail and the page fills with results`() {
        openOnSearch()
        press(Key.DirectionRight) // nothing there yet
        compose.onNode(box).assertIsFocused()
        press(Key.DirectionCenter)
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("accen")
        compose.waitForIdle()
        compose.onNode(hasText("No settings found.")).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assertIsFocused() // still typing
        compose.onNode(hasText("Accent Color")).assertExists()
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
        compose.onNode(isFocused()).assert(hasText("Accent Color"))
        back()
        compose.onNode(box).assertIsFocused()
    }

    @Test fun `Back leaves the search box on its button`() {
        openOnSearch()
        press(Key.DirectionCenter)
        compose.onNode(hasSetTextAction()).assertIsFocused()
        back()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNode(box).assertIsFocused()
    }

    @Test fun `a tap on search types there, whatever section was open`() {
        open(SettingsCategory.LAYOUT)
        compose.onNode(box).performSemanticsAction(SemanticsActions.OnClick) // no key was pressed, as on a phone held sideways
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("accen")
        compose.waitForIdle()
        compose.onNode(hasText("Accent Color")).assertExists()
    }

    @Test fun `search works among the tabs of the top bar style`() {
        openOnSearch(SettingsScreenHarness(SettingsUiStyle.HORIZON), pressesToRail = 0)
        press(Key.DirectionCenter)
        compose.onNode(hasSetTextAction()).performTextInput("accen")
        compose.waitForIdle()
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assert(hasText("Accent Color"))
    }

    @Test fun `Themes and Look opens on the theme in use`() {
        open(SettingsCategory.APPEARANCE)
        compose.onNode(isFocused()).assert(hasContentDescription("Classic"))
    }

    /** Opens the row [title] of the page [at], whose page then takes its place, and comes back. */
    private fun comesBackTo(at: SettingsCategory, title: String, unfold: String? = null) {
        val harness = SettingsScreenHarness()
        var away by mutableStateOf(false)
        SettingsCategoryLaunch.pending.value = at
        compose.setContent {
            val kept = rememberSaveableStateHolder()
            if (!away) kept.SaveableStateProvider("settings") { harness.Content() }
            else BasicText("The page it opened", Modifier.focusable())
        }
        compose.waitForIdle()
        fun open(row: String) {
            compose.onNode(hasText(row) and hasClickAction() and hasAnyAncestor(hasScrollAction())).performScrollTo().performSemanticsAction(SemanticsActions.RequestFocus)
            press(Key.DirectionCenter)
        }
        unfold?.let(::open)
        open(title)
        assertEquals(1, harness.opened.size)
        away = true
        compose.waitForIdle()
        away = false
        compose.mainClock.advanceTimeBy(5_000) // Past every wait that could still move it
        compose.waitForIdle()
        compose.onNode(isFocused()).assert(hasText(title))
        compose.picture("tv settings back on $title")
    }

    @Test fun `back from a piece of Themes and Look lands on its card`() = comesBackTo(SettingsCategory.APPEARANCE, "Title Pages")
    @Test fun `back from a page of Home Content lands on its row`() = comesBackTo(SettingsCategory.LAYOUT, "Collections", unfold = "Home Screen Rows")
    @Test fun `back from Search Results lands on its row`() = comesBackTo(SettingsCategory.LAYOUT, "Search Results")
    @Test fun `back from Plugins lands on its row`() = comesBackTo(SettingsCategory.CONTENT_DISCOVERY, "Plugins")

    @Test fun `a piece asked for from elsewhere opens its page`() {
        SettingsCategoryLaunch.pendingPiece = LookPiece.SCREENSAVER
        val harness = SettingsScreenHarness()
        open(SettingsCategory.APPEARANCE, harness)
        assertEquals(listOf("look_piece/SCREENSAVER?title=&fallback="), harness.opened)
    }

    @Test fun `a search result of a piece opens its page on that setting`() {
        val harness = SettingsScreenHarness()
        openOnSearch(harness)
        press(Key.DirectionCenter)
        compose.onNode(hasSetTextAction()).performTextInput("blur unwatched")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
        press(Key.DirectionCenter)
        assertEquals(1, harness.opened.size)
        assertTrue(harness.opened.single().startsWith("look_piece/TITLE_PAGES?title="))
    }

    @Test fun `a setting of Search found in Settings opens the Search Results page`() {
        val harness = SettingsScreenHarness()
        openOnSearch(harness)
        press(Key.DirectionCenter)
        compose.onNode(hasSetTextAction()).performTextInput("search results order")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
        press(Key.DirectionCenter)
        assertEquals(listOf("search results"), harness.opened)
    }

    @Test fun `Music's Integrations opens over Settings, not in the Music page`() {
        val harness = SettingsScreenHarness()
        open(SettingsCategory.MUSIC, harness)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.picture("tv settings music")
        compose.onNode(isFocused()).assert(hasText("Integrations"))
        press(Key.DirectionCenter)
        assertEquals(listOf("music_integrations"), harness.opened)
    }

    @Test fun `Integrations opens on tracking and comes back to the service that was opened`() {
        open(SettingsCategory.INTEGRATION)
        compose.onNode(isFocused()).assert(hasText("Trakt"))
        repeat(30) { press(Key.DirectionDown) }
        compose.onNode(isFocused()).assert(hasText("Playback Webhooks", ignoreCase = true))
        press(Key.DirectionCenter)
        compose.onNode(hasText("Trakt")).assertDoesNotExist()
        back()
        compose.onNode(isFocused()).assert(hasText("Playback Webhooks", ignoreCase = true))
    }

    private val hideUnused = MutableStateFlow(true)

    /** Settings with these pages (of [SideMenuPages]) off and unused. */
    private fun withPagesOff(pages: MutableStateFlow<Set<String>>, test: () -> Unit) {
        mockkStatic("com.nuvio.tv.livetv.data.PagesInUseKt")
        val app = ApplicationProvider.getApplicationContext<SettingsTestApp>()
        val repository = mockk<LiveTvRepository>()
        every { repository.pagesWithNothingToSet(any()) } returns pages
        val layout = mockk<LayoutPreferenceDataStore>(relaxed = true) {
            every { hideUnusedSettings } returns hideUnused
            every { pageCards } returns flowOf(null)
        }
        app.otherComponent = mockk<GeneratedComponent>(moreInterfaces = arrayOf(SettingsPagesOffEntryPoint::class, HomeCardSizeEntryPoint::class)) {
            every { (this@mockk as SettingsPagesOffEntryPoint).liveTvRepository() } returns repository
            every { (this@mockk as SettingsPagesOffEntryPoint).layoutPreferences() } returns layout
            every { (this@mockk as HomeCardSizeEntryPoint).layoutPreferences() } returns layout
        }
        try {
            test()
        } finally {
            app.otherComponent = null
            unmockkStatic("com.nuvio.tv.livetv.data.PagesInUseKt")
        }
    }

    private fun section(name: String) = compose.onAllNodes(hasContentDescription(name) or hasText(name)).fetchSemanticsNodes().size

    /** Waits until the rail has [name], or no longer has it. */
    private fun awaitSection(name: String, there: Boolean) = compose.waitUntil(5_000) { (section(name) > 0) == there }

    @Test fun `a page that is off takes its settings out of the list, and brings them back`() {
        val pages = MutableStateFlow(setOf(SideMenuPages.DISCOVER, SideMenuPages.LIVE_TV, SideMenuPages.SPORTS, SideMenuPages.YOUTUBE))
        withPagesOff(pages) {
            open(SettingsCategory.PLAYBACK) // The pages' own settings are just under it in the list
            awaitSection("Live TV", there = false)
            awaitSection("Sports", there = false)
            assertTrue("the next one moves up", section("Music") > 0)
            assertTrue("Discover keeps its ratings", section("Discover") > 0)
            compose.picture("pages-off")
            hideUnused.value = false
            awaitSection("Live TV", there = true)
            compose.picture("switch-off")
            hideUnused.value = true
            awaitSection("Live TV", there = false)
            pages.value = emptySet()
            awaitSection("Live TV", there = true)
            awaitSection("Sports", there = true)
        }
    }

    @Test fun `All Settings on a page that is off still opens its settings`() {
        withPagesOff(MutableStateFlow(setOf(SideMenuPages.ON_DEMAND, SideMenuPages.MUSIC))) {
            open(SettingsCategory.MUSIC)
            awaitSection("On Demand", there = false)
            assertTrue(section("Music") > 0)
            compose.picture("music-off")
            compose.waitUntil(5_000) { compose.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(isFocused()).assert(hasText("Integrations"))
        }
    }

    @Test fun `the Downloads page's All Settings lands on Downloads, opened`() {
        open(SettingsCategory.PLAYBACK, section = PlaybackSection.DOWNLOADS)
        compose.onNode(isFocused()).assert(hasText("Downloads"))
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assert(hasText("Show Download Buttons"))
    }

    @Test fun `Essential mode has Downloads in Playback too`() {
        open(SettingsCategory.PLAYBACK, SettingsScreenHarness(mode = ExperienceMode.ESSENTIAL), PlaybackSection.DOWNLOADS)
        compose.onNode(isFocused()).assert(hasText("Downloads"))
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assert(hasText("Show Download Buttons"))
    }

    /** Highlights everything on the page. The rail is left out: resting on a section there opens its page. */
    private fun nothingCutOff() {
        val sections = setOf(
            "Search Settings", "Account & Profiles", "Watch Party", "Themes & Look", "Home Content", "Sidebar", "Launcher", "Content & Addons",
            "Integrations", "Playback", "Discover", "Live TV", "Sports", "nuTube", "Music", "On Demand", "Calendar",
            "Remotes & Buttons", "VPN", "Advanced", "About", "Debug"
        )
        compose.assertNothingCutOff(skip = { it in sections }) {
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
    }

    @Test fun `nothing on Themes and Look is cut off`() {
        open(SettingsCategory.APPEARANCE)
        nothingCutOff()
    }

    @Test fun `nothing on Advanced is cut off, with its switch for unused settings`() {
        open(SettingsCategory.ADVANCED)
        press(Key.DirectionDown)
        compose.onNode(isFocused()).assert(hasText("Hide Unused Settings"))
        compose.picture("advanced-switch")
        nothingCutOff()
    }

    @Test fun `nothing on Integrations is cut off`() {
        open(SettingsCategory.INTEGRATION)
        nothingCutOff()
    }

    @Test fun `nothing in Downloads is cut off`() {
        open(SettingsCategory.PLAYBACK, section = PlaybackSection.DOWNLOADS)
        nothingCutOff()
    }

    @Test fun `nothing in Seek Thumbnails is cut off, nor in its Seekr key box`() {
        SeekThumbSettings.update(ApplicationProvider.getApplicationContext()) { it.copy(enabled = true) }
        open(SettingsCategory.PLAYBACK, section = PlaybackSection.SEEK_THUMBNAILS)
        nothingCutOff()
        compose.onNode(hasText("Seekr API Key") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasSetTextAction()).performTextInput("a-key") // The hint in the empty box lies under it on purpose
        nothingCutOff()
        compose.onNode(hasText("Cancel") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNode(hasText("Seekr API Key") and hasClickAction()).assert(hasText("Not set"))
    }
}
