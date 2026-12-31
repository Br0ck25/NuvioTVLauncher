package com.nuvio.tv.youtube

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.livetv.ui.HomeCardSizeEntryPoint
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** nuTube on a TV has Music's top line: your picture opens your page, and the gear beside it the settings. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class NuTubeYouTvTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var viewModel: YouTubeViewModel
    private val accounts = MutableStateFlow(account(1))

    private fun account(id: Int) = YouTubeAccountState(
        signedIn = true, checked = true, accountName = "Me $id",
        accounts = listOf(1, 2).map { YtAccount(it, "Me $it", null, null, it == id) }
    )

    private fun row(title: String, all: YtYours? = null) = YtRow(title, List(6) { i ->
        YtItem(
            kind = YtKind.VIDEO, videoId = "$title$i", title = "$title $i", author = "A Channel", thumbnail = null, badge = "4:00", isLive = false,
            channelId = "UC$i", percentWatched = 0, source = mockk<MediaItem>(relaxed = true)
        )
    }, all = all)

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        mockkObject(YouTubeAccountScopes)
        every { YouTubeAccountScopes.engine(any(), any<AccountScope>()) } returns mockk(relaxed = true) { every { signInService.isSigned } returns true }
        mockkStatic(EntryPointAccessors::class)
        val layout = mockk<LayoutPreferenceDataStore>(relaxed = true) {
            every { posterCardWidthDp } returns MutableStateFlow(126)
            every { continueWatchingCardStyle } returns MutableStateFlow(com.nuvio.tv.domain.model.ContinueWatchingCardStyle.CARD)
        }
        every { EntryPointAccessors.fromApplication(any(), HomeCardSizeEntryPoint::class.java) } returns mockk { every { layoutPreferences() } returns layout }
        viewModel = YouTubeViewModel(context, mockk(relaxed = true)).apply {
            feedRequested = true
            lastFeedLoadedAt = android.os.SystemClock.elapsedRealtime().coerceAtLeast(1)
        }
        viewModel._state.value = YtUiState(rows = listOf(row("Recommended")), signedIn = true, loading = false)
        val accountModel = mockk<YouTubeAccountViewModel>(relaxed = true) { every { state } returns accounts }
        val store = ViewModelStore()
        ViewModelStore::class.java.getMethod("put", String::class.java, ViewModel::class.java)
            .invoke(store, "androidx.lifecycle.ViewModelProvider.DefaultKey:" + YouTubeAccountViewModel::class.java.name, accountModel)
        val owner = object : ViewModelStoreOwner { override val viewModelStore = store }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NuvioTheme {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { YouTubeScreen({}, { _, _, _ -> }, {}, viewModel) }
            }
        }
        settle()
    }

    @After fun tearDown() = unmockkAll()

    private fun settle(times: Int = 12) = repeat(times) { compose.mainClock.advanceTimeBy(100); Thread.sleep(10); compose.waitForIdle() }
    private fun press(label: String) { compose.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick); settle() }
    private fun key(key: Key) { compose.onRoot().performKeyInput { pressKey(key) }; settle() }
    private fun button(text: String) = compose.onNode(hasText(text) and hasClickAction())

    private fun openYou() {
        press("You")
        compose.runOnUiThread { viewModel._state.value = viewModel._state.value.copy(loading = false, rows = listOf(row("Watched", YtYours.HISTORY))) }
        settle()
    }

    @Test fun `your picture opens your page, with the tabs still there, and Back goes home`() {
        compose.onNodeWithContentDescription("nuTube Settings").assertIsDisplayed()
        openYou()
        assertEquals(YtYours.YOU, viewModel.state.value.yours)
        compose.onNodeWithText("Me 1").assertIsDisplayed()
        button("Manage").assertIsDisplayed()
        button("Home").assertIsDisplayed()
        button("History").assertIsFocused()
        key(Key.DirectionUp)
        compose.onNodeWithContentDescription("Back").assertIsFocused()
        key(Key.DirectionDown)
        button("History").assertIsFocused()
        press("Back")
        assertEquals(null, viewModel.state.value.yours)
        compose.onNodeWithContentDescription("You").assertIsFocused()
    }

    @Test fun `the gear opens the settings, and Manage the accounts`() {
        press("nuTube Settings")
        compose.onNodeWithText("Hide Shorts").assertIsDisplayed()
        openYou()
        button("Manage").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        compose.onNodeWithText("Me 2").assertIsDisplayed()
    }

    @Test fun `another account's page is read anew`() {
        openYou()
        accounts.value = account(2)
        settle()
        assertEquals(YtYours.YOU, viewModel.state.value.yours)
        compose.onNodeWithText("Watched 0").assertDoesNotExist()
        compose.onNodeWithText("Me 2").assertIsDisplayed()
    }
}
