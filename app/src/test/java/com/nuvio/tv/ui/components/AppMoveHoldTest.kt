package com.nuvio.tv.ui.components

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.apps.AppOrder
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.core.apps.InstalledAppsViewModel
import com.nuvio.tv.livetv.home.LiveTvHomeActions
import com.nuvio.tv.livetv.home.LocalLiveTvHomeActions
import com.nuvio.tv.ui.screens.apps.AppsScreen
import com.nuvio.tv.ui.screens.home.AppMoveHolder
import com.nuvio.tv.ui.screens.home.HeroCarouselRow
import com.nuvio.tv.ui.screens.home.HomeSettingsDrawer
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import com.nuvio.tv.ui.screens.home.ModernAppsRowEffects
import com.nuvio.tv.ui.screens.home.ModernAppsRowState
import com.nuvio.tv.ui.screens.home.ModernAppsRowTile
import com.nuvio.tv.ui.screens.home.ModernCarouselItem
import com.nuvio.tv.ui.screens.home.ModernPayload
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.asStable
import com.nuvio.tv.ui.util.dpadVerticalFastScroll
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** "Move" with the button held: the app stays whole on screen with the highlight, and goes all the way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = LayoutTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppMoveHoldTest {
    @get:Rule val compose = createComposeRule()

    private val start = (0 until 30).map { InstalledApp("app$it", "App number $it", false) }
    private val apps = MutableStateFlow(start)
    private var saved = start.map { it.packageName }

    /** The order is saved at once and shown [LATE] ms later, as on a TV. */
    private val late = ArrayDeque<Pair<Long, List<InstalledApp>>>()
    private var clock = 0L

    private val model by lazy {
        val icon = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        fun moved(app: InstalledApp, by: Int) {
            saved = AppOrder.move(saved, app.packageName, by) ?: return
            late.addLast(clock + LATE to AppOrder.apply(start, saved))
        }
        mockk<InstalledAppsViewModel>(relaxed = true) {
            every { this@mockk.apps } returns this@AppMoveHoldTest.apps
            every { pageApps } returns this@AppMoveHoldTest.apps
            every { homeApps } returns this@AppMoveHoldTest.apps
            every { move(any(), any()) } answers { moved(firstArg(), secondArg()) }
            every { moveOnPage(any(), any()) } answers { moved(firstArg(), secondArg()) }
            every { moveAmongAll(any(), any()) } answers { moved(firstArg(), secondArg()) }
            coEvery { image(any(), any()) } returns icon
        }
    }

    private fun pass(ms: Long) = repeat((ms / 10).toInt()) {
        clock += 10
        while (late.isNotEmpty() && late.first().first <= clock) apps.value = late.removeFirst().second
        compose.mainClock.advanceTimeBy(10)
        ShadowLooper.idleMainLooper()
    }

    private fun show(content: @Composable () -> Unit) {
        asTelevision()
        compose.mainClock.autoAdvance = false
        compose.setContent { NuvioTheme { content() } }
        pass(1_000)
    }

    private val top get() = compose.onAllNodes(isRoot()).fetchSemanticsNodes().last().root as ViewRootForTest

    private fun key(code: Int, action: Int, repeat: Int = 0) {
        compose.runOnUiThread { top.view.rootView.dispatchKeyEvent(KeyEvent(clock, clock, action, code, repeat)) }
    }

    private fun tile(name: String) = compose.onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick) and (hasText(name) or hasContentDescription(name) or hasAnyDescendant(hasText(name) or hasContentDescription(name))),
        useUnmergedTree = true
    )

    private fun pickUp(name: String) {
        tile(name)[0].performSemanticsAction(SemanticsActions.RequestFocus)
        pass(300)
        tile(name)[0].performSemanticsAction(SemanticsActions.OnLongClick)
        pass(600)
        // The menu is a window of its own: in a run that is already warm it can need a moment of real time to open.
        repeat(200) { if (compose.onAllNodes(hasText("Move")).fetchSemanticsNodes().isEmpty()) { Thread.sleep(10); pass(20) } }
        compose.onNode(hasText("Move")).performSemanticsAction(SemanticsActions.OnClick)
        pass(600)
    }

    /** Holds [code] for [ms], looking after every repeat whether [name] is there, whole and highlighted. */
    private fun hold(code: Int, ms: Long, name: String, sideways: Boolean) {
        key(code, KeyEvent.ACTION_DOWN)
        pass(400)
        var repeat = 1
        var seen = 0
        var away = 0
        while (repeat * 50L < ms) {
            key(code, KeyEvent.ACTION_DOWN, repeat++)
            pass(50)
            val node = tile(name).fetchSemanticsNodes().firstOrNull()
            val shown = node?.boundsInRoot
            val part = if (shown == null) 0f else if (sideways) shown.width / node.size.width else shown.height / node.size.height
            // A step to the next line can be half off for the blink the list needs to scroll, never longer.
            away = if (part < 0.4f) away + 1 else 0
            assertTrue("$name shows ${(part * 100).toInt()}% for ${away * 50} ms, after $repeat repeats", away <= 2)
            if (part > 0.99f) seen++
        }
        key(code, KeyEvent.ACTION_UP)
        pass(1_000)
        assertTrue("whole on screen only $seen times of $repeat", seen > repeat / 2)
        assertEquals("the highlight", true, tile(name).fetchSemanticsNodes().first().config.getOrElse(SemanticsProperties.Focused) { false })
    }

    private fun place(name: String) = apps.value.indexOfFirst { it.label == name }

    @Test
    fun `along the row on Home, to its end and back`() {
        show {
            CompositionLocalProvider(LocalLiveTvHomeActions provides LiveTvHomeActions(onHome = true)) {
                Column(Modifier.fillMaxSize().homeKeys().padding(top = 40.dp)) { InstalledAppsHomeRow(48.dp, viewModel = model) }
            }
        }
        pickUp("App number 1")
        hold(KeyEvent.KEYCODE_DPAD_RIGHT, 14_000, "App number 1", sideways = true)
        assertEquals(29, place("App number 1"))
        hold(KeyEvent.KEYCODE_DPAD_LEFT, 14_000, "App number 1", sideways = true)
        assertEquals(0, place("App number 1"))
    }

    @Test
    fun `in Grid's side room the ring of no app is cut off`() {
        apps.value = apps.value.take(4)
        show {
            CompositionLocalProvider(LocalLiveTvHomeActions provides LiveTvHomeActions(onHome = true)) {
                Column(Modifier.fillMaxSize().padding(start = 48.dp, end = 24.dp, top = 40.dp)) { InstalledAppsHomeRow(0.dp, sideRoom = 24.dp, viewModel = model) }
            }
        }
        pass(600)
        assertEquals("lined up with the rows around it", 48f, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().minOf { it.boundsInRoot.left } / compose.density.density, 0.5f)
        compose.assertNothingCutOff { pass(300) }
    }

    /** What Home does with a held arrow above its rows: it moves the highlight by itself, unless something is carried. */
    @Composable
    private fun Modifier.homeKeys() = dpadVerticalFastScroll(rememberScrollState(), resolveVerticalLanding = { null })

    @Test
    fun `along the row on Modern Home, to its end and back`() {
        val move = AppMoveState()
        show {
            val shown by apps.collectAsState()
            var target by remember { mutableIntStateOf(0) }
            val list = rememberLazyListState()
            val holder = remember { AppMoveHolder() }
            val menu = remember { mutableStateOf<InstalledApp?>(null) }
            val requesters = remember { mutableMapOf<Int, FocusRequester>() }
            val items = shown.map { ModernCarouselItem(it.packageName, it.label, null, null, mockk(relaxed = true), ModernPayload.InstalledApp(it)) }
            val row = ModernAppsRowState(HeroCarouselRow("apps", "Apps", 0, items.asStable()), model, move, menu, holder)
            ModernAppsRowEffects(row, list) { _, index, _ -> target = index }
            Column(Modifier.fillMaxSize().homeKeys().padding(top = 40.dp)) {
                LazyRow(row.moveKeysModifier(list), list, PaddingValues(horizontal = 52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
                        ModernAppsRowTile(row, item.payload as ModernPayload.InstalledApp, target == index, requesters.getOrPut(index) { FocusRequester() }, { target = index }, 12.dp, 130.dp)
                    }
                }
            }
        }
        tile("App number 1")[0].performSemanticsAction(SemanticsActions.RequestFocus)
        pass(300)
        compose.runOnUiThread { move.pickUp("app1") }
        pass(300)
        hold(KeyEvent.KEYCODE_DPAD_RIGHT, 14_000, "App number 1", sideways = true)
        assertEquals(29, place("App number 1"))
        hold(KeyEvent.KEYCODE_DPAD_LEFT, 14_000, "App number 1", sideways = true)
        assertEquals(0, place("App number 1"))
        compose.runOnUiThread { move.drop() }
    }

    @Test
    fun `down the Apps page`() {
        show { AppsScreen(model) }
        pickUp("App number 1")
        hold(KeyEvent.KEYCODE_DPAD_DOWN, 4_000, "App number 1", sideways = false)
        assertTrue("${place("App number 1")}", place("App number 1") > 20)
    }

    @Test
    fun `down the apps in Quick Settings`() {
        show { HomeSettingsDrawer({}, {}, startInApps = true, appsViewModel = model, partyViewModel = mockk(relaxed = true) { every { party.available } returns MutableStateFlow(false) }) }
        pickUp("App number 1")
        hold(KeyEvent.KEYCODE_DPAD_DOWN, 8_000, "App number 1", sideways = false)
        assertTrue("${place("App number 1")}", place("App number 1") > 25)
    }

    @Test
    fun `quick presses all count`() {
        val move = AppMoveState().apply { followed = true; pickUp("a") }
        assertTrue(move.takeStep(held = false, now = 100))
        assertTrue(move.takeStep(held = false, now = 120))
        assertEquals(false, move.takeStep(held = true, now = 170))
        move.landed()
        assertTrue(move.takeStep(held = true, now = 220))
        assertTrue("never stuck", move.takeStep(held = true, now = 900))
    }

    private companion object { const val LATE = 120L }
}
