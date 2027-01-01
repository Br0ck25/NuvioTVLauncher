package com.nuvio.tv.ui.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.nuvio.tv.ui.screens.settings.LookPieceScreen
import com.nuvio.tv.ui.screens.settings.ThemeSettingsScreen

/** Themes & Look, and the page of each of its pieces. */
internal fun NavGraphBuilder.lookPages(navController: NavHostController) {
    settingsComposable(Screen.ThemeSettings.route) {
        ThemeSettingsScreen(
            onBackPress = { navController.popBackStack() },
            onOpenRoute = { navController.navigate(it) }
        )
    }

    settingsComposable(
        Screen.LookPiece.route,
        listOf(navArgument("piece") { type = NavType.StringType }) + listOf("title", "fallback").map { navArgument(it) { type = NavType.StringType; defaultValue = "" } }
    ) { entry ->
        LookPieceScreen(
            name = entry.arguments?.getString("piece"),
            jumpTo = entry.arguments?.getString("title").orEmpty(),
            fallback = entry.arguments?.getString("fallback").orEmpty(),
            onBackPress = { navController.popBackStack() }
        )
    }
}
