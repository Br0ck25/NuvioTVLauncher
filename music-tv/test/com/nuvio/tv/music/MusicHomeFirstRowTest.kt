package com.nuvio.tv.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.allowHardware
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.nuvio.tv.R
import com.nuvio.tv.mobile.BarLook
import com.nuvio.tv.mobile.BarStyle
import com.nuvio.tv.mobile.MobileFootedPage
import com.nuvio.tv.mobile.UnderBar
import com.nuvio.tv.mobile.underTopLine
import com.nuvio.tv.ui.components.pageBackground
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import com.nuvio.tv.ui.testing.TabletPill
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.youtube.AccountScope
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** What Music's Home opens with is whole: the big picture, then all of Quick Picks above whatever stands at the bottom. And an artist's songs are one list. */
@OptIn(DelicateCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h924dp-port-xhdpi", application = LayoutTestApp::class)
class MusicHomeFirstRowTest {
    @get:Rule(order = 1) val compose = createComposeRule()
    @get:Rule(order = 0) val touch = TabletPill(byFinger = true)
    private val app get() = ApplicationProvider.getApplicationContext<Context>()

    private val remote = object : InputModeManager {
        override val inputMode = InputMode.Keyboard
        override fun requestInputMode(inputMode: InputMode) = true
    }

    private fun art(from: Long, to: Long): String {
        val file = File.createTempFile("art", ".png")
        val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        Canvas(picture).drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 400f, 400f, from.toInt(), to.toInt(), Shader.TileMode.CLAMP) })
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 90, it) }
        return "file://${file.path}"
    }
    private val arts by lazy { listOf(art(0xFF6A357A, 0xFFE0903A), art(0xFF35607A, 0xFF1B2B3A), art(0xFF7A3535, 0xFFE0C03A)) }
    private val names = listOf("Paper Lanterns" to "The Night Ferries", "Gold Dust Road" to "Marlow & Vine", "Slow Tide" to "Hollis Grey", "Northbound" to "Cedar Arcade", "Afterglow" to "Juno Park", "Velvet Static" to "Radio Atlas")
    private fun song(i: Int) = names[i % 6].let { (title, artist) -> Song("v$i", if (i < 6) title else "$title $i", artist, arts[i % 3], durationText = "3:1${i % 10}") }
    private val long = "Songs for Toddlers, The Greatest Hits & Nursery Rhymes for Every Long Drive Home"

    @Before fun openMusic() {
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(app).allowHardware(false).coroutineContext(Dispatchers.Main.immediate).build())
        val opening = CoroutineScope(Dispatchers.Main).launch { MusicRuntime.attach(1, AccountScope.MUSIC) {} }
        repeat(100) { if (opening.isActive) { Thread.sleep(20); ShadowLooper.idleMainLooper() } }
        assertTrue(opening.isCompleted)
    }

    @After fun closeMusic() { MusicRuntime.current?.close(app) }

    private fun settle(times: Int = 20) = repeat(times) { compose.mainClock.advanceTimeBy(100); Thread.sleep(10); compose.waitForIdle() }

    private fun playing() {
        val field = MusicPlayerStore::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (field.get(MusicPlayer) as MutableStateFlow<MusicPlayerStore.State>).value =
            MusicPlayerStore.State(song = song(9), queue = listOf(song(9)), index = 0, isPlaying = true, positionMs = 22_000, durationMs = 225_000)
    }

    /** A page of Music as [MusicScreen] draws it, on a phone with its bar and what plays at the bottom. */
    private fun page(phone: Boolean, content: @Composable (MusicHeroState, MusicPageArt) -> Unit) {
        compose.mainClock.autoAdvance = false
        val music: @Composable () -> Unit = { MusicTextTheme {
            if (phone) MusicBarPages(MusicTab.HOME, searching = false) {}
            val hero = remember { MusicHeroState() }
            val art = remember { MusicPageArt() }
            val state = MusicPlayer.state.value
            Box(Modifier.fillMaxSize().pageBackground(NuvioTheme.colors.Page)) {
                MusicHeroBackdrop(hero)
                MusicPageBackdrop(art)
                MobileFootedPage(if (phone && state.song != null) { { MusicMiniPlayer(state, {}, {}) } } else null) { Column(Modifier.fillMaxSize()) {
                    MusicTopNavigation(MusicTab.HOME, {}, state, null, false, {}, {}, {}, {}, {}, MusicBarButtons(), remember { FocusRequester() }, inBar = phone)
                    Box(Modifier.underTopLine().weight(1f)) { content(hero, art) }
                } }
            }
        } }
        compose.setContent { NuvioTheme { if (phone) UnderBar("music", BarLook(BarStyle.EXPANDED)) { music() } else CompositionLocalProvider(LocalInputModeManager provides remote) { music() } } }
        settle(30)
    }

    private fun home(name: String, title: String = "Songs for a Long Drive", phone: Boolean = true) {
        val shelf = HomeShelf("Recently Played", listOf(ShelfItem(title, "Marlow & Vine", arts[0], "h1", null), ShelfItem("Another", "Someone", arts[1], "h2", null)))
        val mixes = (1..4).map { MusicCuratedMix("daily-$it", "Daily Mix $it", listOf(names[it].second, names[it + 1].second), (it..it + 5).map(::song)) }
        page(phone) { hero, _ ->
            MusicHomeScreen(
                MusicHomeState(loading = false, shelves = listOf(shelf), curation = MusicCuration(quickPicks = (0..8).map(::song), dailyMixes = mixes)),
                onShelfItemClick = { _, _ -> }, onHeroDetails = {}, onLoadMore = {}, onRetry = {}, hero = hero, likedCount = 128
            )
        }
        touch.picture(compose, "first row $name")
    }

    private fun place(text: String): Rect = compose.onAllNodesWithText(text).onFirst().fetchSemanticsNode().boundsInRoot

    private fun phoneHome(name: String, title: String = "Songs for a Long Drive", plays: Boolean = true) {
        touch.touch()
        if (plays) playing()
        home(name, title)
        val covered = if (plays) place("Northbound 9").top else compose.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Quick Picks ends above what stands at the bottom", place("Paper Lanterns").bottom <= covered)
        assertTrue("The big picture's name is under the chips", place(title).top >= place(app.getString(R.string.music_tab_discover)).bottom)
    }

    @Test fun `on a phone`() {
        phoneHome("phone")
        compose.onNodeWithTag("page").performTouchInput { swipe(center, center.copy(y = center.y - 420), 600) }
        settle()
        touch.picture(compose, "first row phone scrolled")
    }

    @Test fun `on a phone with nothing playing`() = phoneHome("phone quiet", plays = false)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `on a short phone`() = phoneHome("short", long)
    @Test @Config(qualifiers = "de-w360dp-h740dp-port-xhdpi") fun `on a small phone in German`() = phoneHome("german", long)
    @Test @Config(qualifiers = "w800dp-h1280dp-port-xhdpi") fun `on a tablet held upright`() = phoneHome("tablet")

    private fun television() {
        asTelevision()
        home("tv", phone = false)
        val first = compose.onAllNodes(hasText("Paper Lanterns") and hasClickAction()).onFirst()
        fun fits() = first.fetchSemanticsNode().run { positionInRoot.y + size.height <= root!!.semanticsOwner.rootSemanticsNode.size.height }
        assertTrue("All of Quick Picks shows", fits())
        first.performSemanticsAction(SemanticsActions.RequestFocus)
        settle()
        assertTrue("and when highlighted", fits())
        touch.picture(compose, "first row tv highlighted")
        compose.assertNothingCutOff { settle(5) }
    }

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV`() = television()

    /** Not performScrollToNode, which never ends while the clock stands still. */
    private fun down(by: Float) {
        compose.onAllNodes(hasScrollToKeyAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, by * 2) }
        settle()
    }

    private fun artist(name: String, phone: Boolean) {
        val albums = HomeShelf("Albums", listOf(ShelfItem("Peaches", "Album \u2022 2026", arts[2], null, "MPRE1"), ShelfItem("Older", "Album \u2022 2014", arts[1], null, "MPRE2")))
        page(phone) { _, art ->
            MusicDetailScreen(
                MusicDetailState(open = true, browseId = "UC1", title = "The Night Ferries", type = BrowseType.ARTIST, thumbnailUrl = arts[0], songs = (0..11).map(::song), sections = listOf(albums)),
                {}, {}, {}, {}, { _, _ -> }, {}, pageArt = art
            )
        }
        down(if (phone) 420f else 260f)
        touch.picture(compose, "$name closed")
        compose.onNodeWithText("See All").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        touch.picture(compose, "$name open")
    }

    @Test fun `on a phone the rest of an artist's songs follow the popular ones, above the latest release`() {
        touch.touch()
        artist("artist phone", phone = true)
        fun top(i: Int) = compose.onAllNodes(hasText(song(i).title) and hasClickAction()).onFirst().getUnclippedBoundsInRoot().top.value
        val apart = top(7) - top(6)
        assertEquals("The sixth song comes right after the fifth", apart, top(5) - top(4), 1f)
        assertEquals("All as far apart", apart, top(8) - top(7), 1f)
        down(420f)
        touch.picture(compose, "artist phone end")
        assertTrue(compose.onAllNodesWithText("Latest Release").onFirst().getUnclippedBoundsInRoot().top.value > top(11))
    }

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi") fun `on a TV the latest release stays beside an artist's popular songs`() {
        asTelevision()
        artist("artist tv", phone = false)
        fun left(i: Int) = compose.onAllNodes(hasText(song(i).title) and hasClickAction()).onFirst().getUnclippedBoundsInRoot().left.value
        (5..6).forEach { assertEquals("The rest goes on in the same column", left(4), left(it), 1f) }
    }
}
