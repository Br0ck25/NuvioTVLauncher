package com.nuvio.tv.launcher

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nuvio.tv.DrawerItem
import com.nuvio.tv.ui.components.GlobalStatsOverlay
import com.nuvio.tv.ui.navigation.NuvioNavHost
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.tv.material3.Text

/**
 * Phone support. The TV screens are the one UI; a phone differs only at a few edges, each of which asks [isPhone]
 * (the idea MyListsTV uses): the side menu becomes a bottom bar here, and later Home, grids and the player adapt.
 * See CLAUDE.md, "Phone plan".
 */
object LauncherPhone {
    /** A phone or tablet, as opposed to a TV box: no TV user interface and no Leanback feature. */
    fun isPhone(c: Context): Boolean =
        (c.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) != Configuration.UI_MODE_TYPE_TELEVISION &&
            !c.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)

    /** The screen is taller than it is wide. */
    fun isPortrait(c: Context): Boolean = c.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
}

/** [LauncherPhone.isPhone] for the current composition (the Activity handles configuration changes itself). */
@Composable
fun rememberIsPhone(): Boolean = LauncherPhone.isPhone(LocalContext.current)

/** Home on a phone: the side margin (the TV's is wide for the overscan and the side menu). */
@Composable
fun phoneHomeRowPadding(tv: Dp): Dp = if (rememberIsPhone()) 16.dp else tv

/** Home on a phone: the share of the screen height the rows get (the hero above shrinks to match). */
@Composable
fun phoneHomeRowsFraction(tv: Float): Float = if (rememberIsPhone()) 0.7f else tv

/**
 * A finger tap on a TV card. The TV cards act on D-pad select and accessibility clicks only, so on a phone a tap did
 * nothing; this adds the tap. On a TV it adds nothing.
 */
@Composable
fun Modifier.phoneTap(onClick: () -> Unit, onLongPress: (() -> Unit)? = null): Modifier {
    if (!rememberIsPhone()) return this
    val latest = androidx.compose.runtime.rememberUpdatedState(onClick)
    val latestLong = androidx.compose.runtime.rememberUpdatedState(onLongPress)
    return pointerInput(Unit) {
        detectTapGestures(onTap = { latest.value() }, onLongPress = { latestLong.value?.invoke() })
    }
}

/** Pages that fit in the bar: Settings (pinned) always stays, the rest are the first ones in menu order. */
private fun barItems(all: List<DrawerItem>): List<DrawerItem> {
    val pages = all.filter { !it.isGroup && !it.isChild && it.appPackage == null && it.route != com.nuvio.tv.ui.navigation.Screen.Apps.route }
    val pinned = pages.filter { it.pinnedBottom }
    return pages.filter { !it.pinnedBottom }.take(5 - pinned.size) + pinned
}

/** The phone's replacement for the side menu: the same pages in a bottom bar, with the NavHost above it. */
@Composable
fun LauncherPhoneScaffold(
    navController: NavHostController,
    startDestination: String,
    currentRoute: String?,
    rootRoutes: Set<String>,
    drawerItems: List<DrawerItem>,
    selectedDrawerRoute: String?,
    hideBuiltInHeaders: Boolean,
    onSelect: (DrawerItem) -> Unit,
) {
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
                    PhoneBarButton(item, selected = selectedDrawerRoute == item.route, onClick = { onSelect(item) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.PhoneBarButton(item: DrawerItem, selected: Boolean, onClick: () -> Unit) {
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
