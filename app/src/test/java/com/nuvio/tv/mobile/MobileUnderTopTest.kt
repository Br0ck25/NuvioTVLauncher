package com.nuvio.tv.mobile

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.testing.TabletPill
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** An upright phone's list goes on up behind the chips and the clock, and rests where it did. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h924dp-port-xhdpi", application = android.app.Application::class)
class MobileUnderTopTest {
    @get:Rule(order = 1) val compose = createComposeRule()
    @get:Rule(order = 0) val touch = TabletPill(byFinger = true)
    private val state = LazyListState()
    private val tapped = mutableListOf<String>()

    @Before fun touchscreen() = touch.touch()

    /** White rows of 100 dp under a page's fixed line of [line] with one chip; the clock's room is 24 dp. */
    private fun show(line: Dp = 56.dp, route: String = "library", padded: Boolean = true) {
        compose.setContent { NuvioTheme { UnderBar(route, BarLook(BarStyle.EXPANDED)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.overList().fillMaxWidth().height(line)) {
                    Box(Modifier.size(80.dp, 40.dp).background(Color.Red).clickable { tapped += "chip" }.testTag("chip"))
                }
                LazyColumn(
                    Modifier.fillMaxSize().runsUnderTop(state), state,
                    contentPadding = if (padded) underTop(state, PaddingValues(top = 10.dp)) else PaddingValues(top = 10.dp)
                ) {
                    items(30) { Box(Modifier.fillMaxWidth().height(100.dp).background(Color.White).clickable { tapped += "row $it" }.testTag("row $it")) }
                }
            }
        } } }
        compose.waitForIdle()
    }

    private fun top(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().top
    private fun scrollTo(row: Int, by: Int = 0) {
        compose.runOnIdle { runBlocking { state.scrollToItem(row, by) } }
        compose.waitForIdle()
    }
    private fun screen(): Bitmap {
        val view = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        return compose.runOnUiThread { Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) } }
    }
    private fun Bitmap.light(x: Int, yDp: Int) = Color(getPixel(x, yDp * 2)).red

    @Test fun `it rests under the chips, also when scrolled back by the app`() {
        show()
        assertEquals((24 + 56 + 10).dp, top("row 0"))
        scrollTo(5)
        assertEquals("a row scrolled to is clear of the chips", (24 + 56 + 10).dp, top("row 5"))
        scrollTo(0)
        assertEquals((24 + 56 + 10).dp, top("row 0"))
        assertTrue("nothing above it at rest", screen().light(600, 50) < 0.2f)
    }

    @Test fun `scrolled, it shows faintly behind the chips and the clock without a line`() {
        show()
        scrollTo(3, 60)
        val picture = screen()
        val lights = (2..100 step 2).map { picture.light(600, it) }
        assertTrue("$lights", lights.first() in 0.03f..0.2f && lights.last() > 0.95f)
        assertTrue("one step is a line across the page: $lights", lights.zipWithNext().all { (a, b) -> b - a in -0.02f..0.15f })
        assertEquals("the chip stays in front", Color.Red, Color(picture.getPixel(80, (24 + 20) * 2)))
    }

    @Test fun `a tap between the chips opens nothing`() {
        show()
        scrollTo(3, 60)
        compose.onRoot().performTouchInput { click(Offset(600f, 50 * 2f)) }
        assertEquals(emptyList<String>(), tapped)
        compose.onNodeWithTag("chip").performTouchInput { click() }
        compose.onRoot().performTouchInput { click(Offset(600f, 300 * 2f)) }
        compose.waitForIdle()
        assertEquals(2, tapped.size)
        assertEquals("chip", tapped.first())
    }

    @Test fun `under a video, on Home and without the padding a list ends where it did`() {
        show(line = 260.dp)
        assertEquals((24 + 260 + 10).dp, top("row 0"))
        scrollTo(3, 60)
        assertTrue(screen().light(600, 200) < 0.2f)
    }

    @Test fun `without its padding a list stays as it was`() {
        show(padded = false)
        assertEquals((24 + 56 + 10).dp, top("row 0"))
        scrollTo(3, 60)
        assertTrue(screen().light(600, 50) < 0.2f)
    }

    @Test fun `a page that scrolls as a whole does the same`() {
        compose.setContent { NuvioTheme { UnderBar("settings", BarLook(BarStyle.EXPANDED)) {
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxSize().runsUnderTop(scroll).verticalScroll(scroll).padding(underTop(scroll))) {
                repeat(20) { Box(Modifier.fillMaxWidth().height(100.dp).background(Color.White).testTag("row $it")) }
            }
        } } }
        compose.waitForIdle()
        assertEquals(24.dp, top("row 0"))
    }
}

/** A TV's lists keep their edges. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class UnderTopOnTvTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `nothing changes on a TV`() {
        val usual = PaddingValues(top = 10.dp)
        var given: PaddingValues? = null
        var modifier: Modifier? = null
        compose.setContent {
            val state = LazyListState()
            given = underTop(state, usual)
            modifier = Modifier.runsUnderTop(state).overList().underTopLine()
        }
        compose.waitForIdle()
        assertTrue(given === usual)
        assertTrue(modifier === Modifier)
    }
}
