package com.nuvio.tv.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.core.apps.AppTileShape
import com.nuvio.tv.core.apps.AppTileShapeStore
import com.nuvio.tv.core.apps.AppsRowOrientation
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.core.apps.InstalledAppsViewModel
import com.nuvio.tv.livetv.home.LiveTvHomeActions
import com.nuvio.tv.livetv.home.LocalLiveTvHomeActions
import com.nuvio.tv.ui.screens.apps.AppsScreen
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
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

/** With banner tiles, a wide tile shows an app's banner and an upright one its square icon, both whole. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = LayoutTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppBannerTileTest {
    @get:Rule val compose = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val apps = (1..8).map { InstalledApp("app$it", "Banner app $it", isTvApp = it % 2 == 0) }

    /** Green, with a red mark at its left end and a blue one at its right; each mark is a tenth of the width. */
    private fun art(w: Int, h: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
        Canvas(it).apply {
            drawColor(GREEN)
            drawRect(w * 0.03f, h * 0.4f, w * 0.13f, h * 0.6f, Paint().apply { color = Color.RED })
            drawRect(w * 0.87f, h * 0.4f, w * 0.97f, h * 0.6f, Paint().apply { color = Color.BLUE })
        }
    }

    private val model = mockk<InstalledAppsViewModel>(relaxed = true) {
        every { this@mockk.apps } returns MutableStateFlow(this@AppBannerTileTest.apps)
        every { pageApps } returns MutableStateFlow(this@AppBannerTileTest.apps)
        every { homeApps } returns MutableStateFlow(this@AppBannerTileTest.apps)
        coEvery { image(any(), AppTileShape.BANNER, any()) } returns art(640, 360)
        coEvery { image(any(), AppTileShape.SQUARE, any()) } returns art(192, 192)
    }

    @Before fun banners() = listOf(false, true).forEach { AppTileShapeStore.set(context, AppTileShape.BANNER, it) }
    /** The settings outlive a test: back to what a new install has. */
    @After fun defaults() {
        AppsRowOrientation.set(context, AppsRowOrientation.LANDSCAPE)
        AppTileShapeStore.set(context, AppTileShape.CIRCLE)
        AppTileShapeStore.set(context, AppTileShape.PILL, menu = true)
    }

    private fun pass() { compose.mainClock.advanceTimeBy(1_000); ShadowLooper.idleMainLooper(); compose.mainClock.advanceTimeBy(300) }

    private fun show(orientation: AppsRowOrientation, content: @Composable () -> Unit) {
        AppsRowOrientation.set(context, orientation)
        asTelevision()
        compose.mainClock.autoAdvance = false
        compose.setContent { NuvioTheme { content() } }
        pass()
    }

    /** Every tile on screen has both marks, as wide as each other. */
    private fun bothEnds(upright: Boolean) {
        val nodes = compose.onAllNodes(hasContentDescription("Banner app", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.boundsInRoot.width >= it.size.width - 1 }
        assertTrue("${nodes.size} tiles", nodes.size >= 4)
        val view = (compose.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        val screen = compose.runOnUiThread { Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) } }
        nodes.forEach { node ->
            val at = node.boundsInRoot
            assertEquals(upright, at.height > at.width)
            val line = (at.left.toInt() until at.right.toInt()).map { screen.getPixel(it, at.center.y.toInt()) }
            val red = line.count { Color.red(it) > 200 && Color.blue(it) < 60 && Color.green(it) < 60 }
            val blue = line.count { Color.blue(it) > 200 && Color.red(it) < 60 && Color.green(it) < 60 }
            val whole = at.width / 10
            assertEquals("its left end", whole, red.toFloat(), 3f)
            assertEquals("its right end", whole, blue.toFloat(), 3f)
            // The picture is as tall as it should be (a square icon is a square), and its color goes on to the tile's ends.
            val column = (at.top.toInt() until at.bottom.toInt()).count { Color.red(screen.getPixel((at.left + at.width * 0.08f).toInt(), it)) > 200 }
            assertEquals("its height", (if (upright) at.width else at.height) / 5, column.toFloat(), 3f)
            listOf(at.top + at.height * 0.08f, at.bottom - at.height * 0.08f).forEach { assertEquals(GREEN, screen.getPixel(at.center.x.toInt(), it.toInt())) }
        }
        compose.assertNothingCutOff { pass() }
    }

    private fun page(orientation: AppsRowOrientation) { show(orientation) { AppsScreen(model) }; bothEnds(!orientation.landscape) }

    private fun home(orientation: AppsRowOrientation) {
        show(orientation) {
            CompositionLocalProvider(LocalLiveTvHomeActions provides LiveTvHomeActions(onHome = true)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 40.dp)) { InstalledAppsHomeRow(48.dp, tileAspect = if (orientation.landscape) null else 2f / 3f, viewModel = model) }
            }
        }
        bothEnds(!orientation.landscape)
    }

    @Test fun `upright on the Apps page`() = page(AppsRowOrientation.PORTRAIT)
    @Test fun `wide on the Apps page`() = page(AppsRowOrientation.LANDSCAPE)
    @Test fun `upright on Home`() = home(AppsRowOrientation.PORTRAIT)
    @Test fun `wide on Home`() = home(AppsRowOrientation.LANDSCAPE)
}

private const val GREEN = 0xFF207040.toInt()
