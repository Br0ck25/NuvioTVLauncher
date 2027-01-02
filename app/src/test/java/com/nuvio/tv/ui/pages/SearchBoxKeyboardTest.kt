package com.nuvio.tv.ui.pages

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.mui.MuiSearchFilter
import com.nuvio.tv.livetv.mui.MuiSearchModel
import com.nuvio.tv.livetv.mui.MuiSearchTab
import com.nuvio.tv.livetv.mui.tabsFor
import com.nuvio.tv.livetv.ui.SearchScope
import com.nuvio.tv.ui.components.picture
import com.nuvio.tv.ui.screens.search.RecentSearchesSection
import com.nuvio.tv.ui.screens.search.SearchInputField
import com.nuvio.tv.ui.screens.search.SearchOpening
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.BoxKeyboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Search's box with a remote: passing over it opens no keyboard, so the filter beside it can be reached; OK opens it and Back closes it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchBoxKeyboardTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var view: View
    private var query by mutableStateOf("")
    private var submitted = 0
    private val box get() = compose.onNode(hasSetTextAction())
    private val filter get() = compose.onNode(hasText("Everything") and hasClickAction())

    private fun model(): MuiSearchModel {
        val settings = LiveTvSettings(showInSidebar = true, onDemandEnabled = true)
        return MuiSearchModel("", settings, MuiSearchTab.EVERYTHING, tabsFor(settings), SearchScope(true, true, true), {}, {})
    }

    private fun open(television: Boolean = true) {
        if (television) asTelevision()
        val model = model()
        compose.setContent {
            view = LocalView.current
            NuvioTheme {
                Column(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
                    SearchInputField(
                        query = query, canMoveToResults = false, voiceFocusRequester = null, searchFocusRequester = remember { FocusRequester() },
                        onSearchFieldFocusChanged = {}, onVoiceFocusChanged = {}, onQueryChanged = { words, _ -> query = words }, onSubmit = { submitted++ },
                        showVoiceSearch = false, isVoiceListening = false, voiceRmsLevel = 0f, onVoiceSearch = {}, onMoveToResults = {}, onOpenDiscover = {},
                        showDiscoverButton = true, placeholder = "Search movies, series, channels, nuTube & Music", keyboardController = null,
                        filter = { MuiSearchFilter(model, remember { FocusRequester() }) }
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Discover", substring = true).performSemanticsAction(SemanticsActions.RequestFocus)
        settle()
    }

    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(600); compose.waitForIdle() }

    private fun keyboardUp() = compose.runOnIdle { shadowOf(view.context.getSystemService(InputMethodManager::class.java)).isSoftInputVisible }

    /** A remote's key goes past the keyboard first; [passedOn] is one that only comes after it, as Fire TV's Back does. */
    private fun press(code: Int, passedOn: Boolean = false) {
        compose.runOnIdle {
            for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
                val event = KeyEvent(action, code)
                if (passedOn || !view.dispatchKeyEventPreIme(event)) view.dispatchKeyEvent(event)
            }
        }
        settle()
    }

    private fun toBox() {
        open()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        box.assertIsFocused()
        assertFalse(keyboardUp())
    }

    @Test fun `Right goes over the box to the filter and no keyboard opens`() {
        toBox()
        compose.picture("search box highlighted")
        compose.assertNothingCutOff { settle() }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        filter.assertIsFocused()
        assertFalse(keyboardUp())
        compose.picture("search filter highlighted")
        compose.assertNothingCutOff { settle() }
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        box.assertIsFocused()
        assertFalse(keyboardUp())
    }

    private fun backStays(passedOn: Boolean) {
        toBox()
        repeat(2) {
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            assertTrue(keyboardUp())
            press(KeyEvent.KEYCODE_BACK, passedOn)
            assertFalse(keyboardUp())
            box.assertIsFocused()
        }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        filter.assertIsFocused()
    }

    @Test fun `OK opens the keyboard, Back closes it and stays on the box`() = backStays(passedOn = false)
    @Test fun `so does a Back the keyboard passed on`() = backStays(passedOn = true)

    @Test fun `a remote whose OK is Enter opens it too, and with words typed Enter searches`() {
        toBox()
        press(KeyEvent.KEYCODE_ENTER)
        assertTrue(keyboardUp())
        assertEquals(0, submitted)
        press(KeyEvent.KEYCODE_D)
        assertEquals("d", query)
        press(KeyEvent.KEYCODE_ENTER)
        assertEquals(1, submitted)
    }

    @Test fun `the keyboard's Done searches and closes it`() {
        toBox()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        box.performImeAction()
        settle()
        assertEquals(1, submitted)
        assertFalse(keyboardUp())
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue(keyboardUp())
    }

    /** Search opened from the menu, in an entry of the back stack that [away] leaves and comes back to. */
    private fun opened(television: Boolean = true) {
        if (television) asTelevision()
        compose.setContent {
            view = LocalView.current
            val first = remember { FocusRequester() }
            val keyboard = remember { BoxKeyboard() }
            val pages = rememberSaveableStateHolder()
            val keys = object : InputModeManager { // As after a remote's first key: in touch mode a plain button takes no highlight
                override val inputMode = if (television) InputMode.Keyboard else InputMode.Touch
                override fun requestInputMode(inputMode: InputMode) = true
            }
            NuvioTheme { CompositionLocalProvider(LocalInputModeManager provides keys) {
                if (!away) pages.SaveableStateProvider("search") {
                    SearchOpening(first, keyboard, onTv = television, skip = { false }, blank = { query.isBlank() })
                    Column(Modifier.fillMaxSize()) {
                        SearchInputField(
                            query = query, canMoveToResults = false, voiceFocusRequester = null, searchFocusRequester = first, boxKeyboard = keyboard,
                            onSearchFieldFocusChanged = {}, onVoiceFocusChanged = {}, onQueryChanged = { words, _ -> query = words }, onSubmit = { submitted++ },
                            showVoiceSearch = true, isVoiceListening = false, voiceRmsLevel = 0f, onVoiceSearch = {}, onMoveToResults = {}, onOpenDiscover = {},
                            showDiscoverButton = true, placeholder = "Search", keyboardController = null,
                            filter = { MuiSearchFilter(model(), remember { FocusRequester() }) }
                        )
                        RecentSearchesSection(listOf("waitin", "dune"), {}, {}, {}, {}, first)
                    }
                }
            } }
        }
        settle()
    }

    private var away by mutableStateOf(false)
    private val voice get() = compose.onNodeWithContentDescription("voice", substring = true, ignoreCase = true)
    private val discover get() = compose.onNodeWithContentDescription("Discover", substring = true)

    private fun startsInTheMiddle(passedOn: Boolean) {
        opened()
        box.assertIsFocused()
        assertTrue(keyboardUp())
        press(KeyEvent.KEYCODE_BACK, passedOn)
        assertFalse(keyboardUp())
        box.assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        filter.assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        voice.assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        discover.assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        box.assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNode(hasText("waitin") and hasClickAction()).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_UP)
        box.assertIsFocused()
        assertFalse(keyboardUp())
    }

    @Test fun `Search opens in the box with the keyboard, and Back leaves everything one press away`() = startsInTheMiddle(passedOn = false)
    @Test fun `so it does where the keyboard passes Back on`() = startsInTheMiddle(passedOn = true)

    private fun comeBack() {
        away = true
        settle()
        away = false
        settle()
        box.assertIsFocused()
        assertFalse(keyboardUp())
    }

    @Test fun `coming back to Search leaves the keyboard closed`() { opened(); comeBack() }
    @Test fun `so it does with words in the box`() { opened(); query = "dune"; comeBack() }

    @Test fun `opened with something to search for, no keyboard covers the results`() {
        query = "dune"
        opened()
        box.assertIsFocused()
        assertFalse(keyboardUp())
    }

    @Test fun `clearing the words goes on typing`() {
        query = "dune"
        open()
        compose.onNodeWithContentDescription("Clear", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals("", query)
        box.assertIsFocused()
        assertTrue(keyboardUp())
    }

    @Test @Config(qualifiers = Screens.PHONE) fun `a finger on the box opens the keyboard at once`() {
        open(television = false)
        box.performClick()
        settle()
        assertTrue(keyboardUp())
    }
}
