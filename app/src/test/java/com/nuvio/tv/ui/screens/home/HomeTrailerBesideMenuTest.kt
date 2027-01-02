package com.nuvio.tv.ui.screens.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.allowHardware
import com.nuvio.tv.DrawerItem
import com.nuvio.tv.LegacySidebarScaffold
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.LocalRootContentInset
import com.nuvio.tv.core.player.BackgroundTrailerController
import com.nuvio.tv.core.player.LocalBackgroundTrailerController
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.BackgroundMode
import com.nuvio.tv.domain.model.FocusedPosterTrailerPlaybackTarget
import com.nuvio.tv.mobile.LocalPhonePages
import com.nuvio.tv.ui.navigation.HOME_MARGIN
import com.nuvio.tv.ui.navigation.PageBesideMenu
import com.nuvio.tv.ui.navigation.insetForMargin
import com.nuvio.tv.ui.testing.TabletPill
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.StableList
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** A full-screen trailer on Home, with the side menu floating over it as a pill, at every Interface Size. */
@OptIn(DelicateCoilApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class HomeTrailerBesideMenuTest(private val percent: Int, private val mode: BackgroundMode) {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}%, {1}")
        fun sizes() = HomeSize.OPTIONS.flatMap { percent -> listOf(BackgroundMode.NORMAL, BackgroundMode.CINEMATIC).map { arrayOf<Any>(percent, it) } }
    }

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val controller = BackgroundTrailerController()

    @After fun normalSize() = HomeSize.set(context, HomeSize())

    private fun settle() = repeat(15) { compose.mainClock.advanceTimeBy(200); Thread.sleep(5); ShadowLooper.idleMainLooper(); compose.waitForIdle() }

    @Composable
    private fun Home() {
        val rows = remember {
            StableList(List(3) { row ->
                HeroCarouselRow("row$row", "Row $row", row, StableList(List(8) {
                    val id = "r$row-$it"
                    val hero = HeroPreview("Film $it", null, "What the film is about.", null, yearText = null, imdbText = null, genres = StableList(), poster = null, backdrop = null, imageUrl = null)
                    ModernCarouselItem(id, "Film $it", null, null, hero, ModernPayload.Catalog(id, id, "movie", "", "Film $it", null, "movie"))
                }))
            })
        }
        ModernHomeContent(
            uiState = HomeUiState(
                isLoading = false,
                heroEnrichmentEnabled = false,
                modernHeroFullScreenBackdropEnabled = true,
                homeBackgroundMode = mode,
                focusedPosterBackdropExpandEnabled = true,
                focusedPosterBackdropExpandDelaySeconds = 1,
                focusedPosterBackdropTrailerEnabled = true,
                focusedPosterBackdropTrailerPlaybackTarget = FocusedPosterTrailerPlaybackTarget.HERO_MEDIA
            ),
            modernPresentation = ModernHomePresentationState(rows, buildCarouselRowLookups(rows.list)),
            focusState = HomeScreenFocusState(),
            enrichingItemId = remember { mutableStateOf(null) },
            enrichedPreviews = remember { mutableStateOf(emptyMap()) },
            failedEnrichmentIds = remember { mutableStateOf(emptySet()) },
            trailerPreviewUrls = mapOf("r0-0" to "https://example.com/trailer.mp4"),
            onNavigateToDetail = { _, _, _ -> },
            onContinueWatchingClick = {},
            onRequestTrailerPreview = { _, _, _, _ -> },
            onLoadMoreCatalog = { _, _, _ -> },
            onRemoveContinueWatching = { _, _, _, _ -> },
            onSaveFocusState = { _, _, _, _, _, _, _, _ -> },
            artworkStartInset = insetForMargin(LocalRootContentInset.current, HOME_MARGIN) // As HomeScreen
        )
    }

    @Test
    fun `no trailer shows at the screen's edge, left of the menu`() {
        HomeSize.set(context, HomeSize(interfacePercent = percent))
        asTelevision()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).allowHardware(false).build())
        val focus = FocusRequester()
        val pages = listOf("Home", "Search", "Library", "Settings").map { DrawerItem(it, it, icon = Icons.Default.Settings) }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NuvioTheme(launcherSkin = AppSkin.MATERIAL) {
                CompositionLocalProvider(
                    LocalContentFocusRequester provides focus,
                    LocalBackgroundTrailerController provides controller,
                    // NuvioNavHost's Home page, in the real menu.
                    LocalPhonePages provides { PageBesideMenu(insetForMargin(LocalRootContentInset.current, HOME_MARGIN)) { HomeSizeScope { Home() } } }
                ) {
                    // Red stands in for the trailer, which plays behind the whole page (NuvioNavHost).
                    Box(Modifier.fillMaxSize().background(Color.Red)) {
                        LegacySidebarScaffold(
                            longPressBackHeld = remember { mutableStateOf(false) }, navController = rememberNavController(), startDestination = "Home",
                            currentRoute = "Home", rootRoutes = pages.map { it.route }.toSet(), drawerItems = pages, selectedDrawerRoute = "Home",
                            sidebarCollapsed = false, hideBuiltInHeaders = false, onNavigate = {}, onExitApp = {}
                        )
                    }
                }
            }
        }
        settle()
        compose.runOnUiThread { runCatching { focus.requestFocus() } }
        settle()
        val request = controller.activeRequest
        assertNotNull("the highlighted card's trailer is asked for", request)
        compose.runOnUiThread { controller.markRendered(request!!.videoUrl); request.onFirstFrameRendered() }
        settle()
        TabletPill().picture(compose, "home-trailer-$percent-$mode")
        val view = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val shot = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(shot)) }
        fun red(x: Int, y: Int) = android.graphics.Color.red(shot.getPixel(x, y))
        assertTrue("the trailer plays behind the page: ${red(1700, 200)}", red(1700, 200) > 150)
        // The shade is darkest at the edge and lets more of the trailer through from there on.
        for (y in listOf(8, 300, 540, 900)) for (x in 0 until 30) assertTrue("the trailer at $x, $y: ${red(x, y)}", red(x, y) < 90)
    }
}
