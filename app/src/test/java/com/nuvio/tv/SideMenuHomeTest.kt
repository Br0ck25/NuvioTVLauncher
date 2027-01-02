package com.nuvio.tv

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.screens.home.LayoutTestApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Home in the side menu opens Home, whatever was opened over it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = LayoutTestApp::class)
class SideMenuHomeTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var nav: NavHostController
    private val page get() = nav.currentDestination?.route

    @Before fun pages() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(nav, Screen.Home.route) { listOf(Screen.Home, Screen.LiveTv, Screen.Library, Screen.Search, Screen.Settings).forEach { composable(it.route) {} } }
        }
        compose.waitForIdle()
    }

    private fun pick(route: String) { compose.runOnUiThread { navigateToDrawerRoute(nav, page, route) }; compose.waitForIdle() }

    @Test
    fun `after a link opened Live TV over Home`() {
        compose.runOnUiThread { nav.navigate(Screen.LiveTv.route) }
        compose.waitForIdle()
        pick(Screen.Home.route)
        assertEquals(Screen.Home.route, page)
    }

    private fun back() { compose.runOnUiThread { nav.popBackStack() }; compose.waitForIdle() }

    @Test
    fun `back from Settings returns to the page it was picked on`() {
        for (from in listOf(Screen.Library, Screen.LiveTv, Screen.Search)) {
            pick(from.route)
            pick(Screen.Settings.route)
            assertEquals(Screen.Settings.route, page)
            back()
            assertEquals(from.route, page)
        }
        pick(Screen.Home.route)
        pick(Screen.Settings.route)
        back()
        assertEquals(Screen.Home.route, page)
    }

    @Test
    fun `another page picked in Settings opens, and neither brings Settings back`() {
        pick(Screen.Library.route)
        pick(Screen.Settings.route)
        pick(Screen.LiveTv.route)
        assertEquals(Screen.LiveTv.route, page)
        pick(Screen.Library.route)
        assertEquals(Screen.Library.route, page)
        pick(Screen.Settings.route)
        pick(Screen.Library.route)
        assertEquals("the page under it", Screen.Library.route, page)
        pick(Screen.Settings.route)
        pick(Screen.Home.route)
        assertEquals(Screen.Home.route, page)
    }

    @Test
    fun `after a link and another page`() {
        compose.runOnUiThread { nav.navigate(Screen.LiveTv.route) }
        compose.waitForIdle()
        pick(Screen.Library.route)
        pick(Screen.Home.route)
        assertEquals(Screen.Home.route, page)
        pick(Screen.LiveTv.route)
        assertEquals(Screen.LiveTv.route, page)
        pick(Screen.Home.route)
        assertEquals(Screen.Home.route, page)
    }
}
