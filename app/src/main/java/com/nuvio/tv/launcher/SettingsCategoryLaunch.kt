package com.nuvio.tv.launcher

import androidx.navigation.NavHostController
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.screens.settings.LookPiece
import com.nuvio.tv.ui.screens.settings.PlaybackSection
import com.nuvio.tv.ui.screens.settings.SettingsCategory
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A page asking Settings to open on one of its own sections (the nuTube page's gear goes to Settings → nuTube).
 * SettingsScreen takes the request when it composes and clears it.
 */
internal object SettingsCategoryLaunch {
    val pending = MutableStateFlow<SettingsCategory?>(null)

    /** The section of [pending]'s page to open and land on (Playback's Downloads), if any. */
    var pendingSection: PlaybackSection? = null

    /** The piece of Themes & Look to open from there (the screensaver's), if any. */
    var pendingPiece: LookPiece? = null

    private const val OPENED_OVER = "settings_opened_over_page"

    /**
     * Opens Settings on top of the page you're on (nuTube's gear, Home's Launcher settings), so Back returns to it.
     * Marked, so leaving for another section takes it off that page again: see [leaveSettingsOpenedOverPage].
     */
    fun openOver(navController: NavHostController, category: SettingsCategory?) {
        if (category != null) pending.value = category
        navController.navigate(Screen.Settings.route) { launchSingleTop = true }
        navController.currentBackStackEntry?.savedStateHandle?.set(OPENED_OVER, true)
    }

    /**
     * Settings picked from the menu (or a remote button) while [MENU_PAGES] shows: over that page, so Back returns to
     * it instead of the start page. False when it opens the usual way: from Home, or a page that isn't one of the menu's.
     */
    fun openFromMenu(navController: NavHostController): Boolean {
        if (navController.currentDestination?.route !in MENU_PAGES) return false
        navController.navigate(Screen.Settings.route) { launchSingleTop = true; restoreState = true }
        navController.currentBackStackEntry?.savedStateHandle?.set(OPENED_OVER, true)
        return true
    }

    private val MENU_PAGES = setOf(
        Screen.Search.route, Screen.Discover.route, Screen.DiscoverMixes.route, Screen.Library.route, Screen.Apps.route,
        Screen.Calendar.route, Screen.LiveTv.route, Screen.Recordings.route, Screen.OnDemand.route, Screen.Sports.route,
        Screen.YouTube.route, Screen.Music.route, Screen.DownloadsPage.route
    )

    /**
     * Before the side menu switches section: Settings opened over a page is closed first, so the page keeps its own
     * place. Otherwise coming back to nuTube (or Home) later reopened Settings, as part of where you'd left it.
     * True when it was closed; Settings keeps its own place for the next time.
     */
    fun leaveSettingsOpenedOverPage(navController: NavHostController): Boolean {
        val entry = navController.currentBackStackEntry ?: return false
        if (entry.destination.route != Screen.Settings.route || entry.savedStateHandle.get<Boolean>(OPENED_OVER) != true) return false
        return navController.popBackStack(Screen.Settings.route, inclusive = true, saveState = true)
    }
}
