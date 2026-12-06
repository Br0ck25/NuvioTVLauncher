package com.nuvio.tv.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.tv.material3.Text
import com.nuvio.tv.DrawerItem
import com.nuvio.tv.ui.components.GlobalStatsOverlay
import com.nuvio.tv.ui.navigation.NuvioNavHost
import com.nuvio.tv.ui.theme.NuvioTheme

/** Pages that fit in the bar: Settings (pinned) always stays, the rest are the first ones in menu order. */
private fun barItems(all: List<DrawerItem>): List<DrawerItem> {
    val pages = all.filter { !it.isGroup && !it.isChild && it.appPackage == null && it.route != com.nuvio.tv.ui.navigation.Screen.Apps.route }
    val pinned = pages.filter { it.pinnedBottom }
    return pages.filter { !it.pinnedBottom }.take(5 - pinned.size) + pinned
}

/** The phone's replacement for the side menu: the same pages in a bottom bar, with the NavHost above it. */
@Composable
fun MobileScaffold(
    navController: NavHostController,
    startDestination: String,
    currentRoute: String?,
    rootRoutes: Set<String>,
    drawerItems: List<DrawerItem>,
    selectedDrawerRoute: String?,
    hideBuiltInHeaders: Boolean,
    onSelect: (DrawerItem) -> Unit,
) {
    // The mobile view hides the Apps row; tell Home to re-read it when this view comes and goes (rotation).
    androidx.compose.runtime.DisposableEffect(Unit) {
        MobileMode.scaffoldShown = true
        com.nuvio.tv.core.apps.AppsRowVisibility.refresh()
        onDispose {
            MobileMode.scaffoldShown = false
            com.nuvio.tv.core.apps.AppsRowVisibility.refresh()
        }
    }
    Column(Modifier.fillMaxSize()) {
        // Search draws its field at the very top; keep it below the status bar (Home draws behind it on purpose).
        val insets = if (currentRoute == com.nuvio.tv.ui.navigation.Screen.Search.route) Modifier.statusBarsPadding() else Modifier
        Box(Modifier.weight(1f).fillMaxWidth().then(insets)) {
            NuvioNavHost(
                navController = navController,
                startDestination = startDestination,
                hideBuiltInHeaders = hideBuiltInHeaders,
                discoverIsRoot = com.nuvio.tv.ui.navigation.Screen.Discover.route in rootRoutes,
            )
            GlobalStatsOverlay()
        }
        if (currentRoute in rootRoutes) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(NuvioTheme.colors.BackgroundElevated)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                barItems(drawerItems).forEach { item ->
                    MobileBarButton(item, selected = selectedDrawerRoute == item.route, onClick = { onSelect(item) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.MobileBarButton(item: DrawerItem, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val painter = item.icon?.let { rememberVectorPainter(it) } ?: item.iconRes?.let { com.nuvio.tv.ui.util.rememberRawSvgPainter(it) }
        if (painter != null) Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.padding(bottom = 2.dp))
        Text(item.label, color = tint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
