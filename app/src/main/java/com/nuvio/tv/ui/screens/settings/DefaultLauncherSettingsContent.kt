package com.nuvio.tv.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.AppNameMode
import com.nuvio.tv.core.apps.AppNameModeStore
import com.nuvio.tv.core.apps.AppTileShape
import com.nuvio.tv.core.apps.AppTileShapeStore
import com.nuvio.tv.core.apps.AppsRowVisibility
import com.nuvio.tv.core.apps.AppsRowBackdropStore
import com.nuvio.tv.core.apps.rememberAppNameMode
import com.nuvio.tv.core.apps.rememberAppTileShape
import com.nuvio.tv.core.launcher.AccessibilityWatchdog
import com.nuvio.tv.core.launcher.LocalAdbSetupFactory
import com.nuvio.tv.launcher.LauncherNowPlayingSettings
import com.nuvio.tv.ui.components.LauncherChoiceRow
import com.nuvio.tv.ui.components.LauncherPanelHeader
import com.nuvio.tv.ui.components.LauncherRow
import com.nuvio.tv.ui.components.LauncherSectionLabel
import com.nuvio.tv.ui.components.LauncherToggleRow
import com.nuvio.tv.ui.components.rememberLauncherSetupState
import kotlinx.coroutines.launch

/** What fills Home's background while an app on the Apps row has the highlight. */
private enum class AppBackground { GLOW, ARTWORK, WALLPAPER }

/**
 * Launcher: Settings → Launcher. Everything the launcher adds, in one place and in the panel look: whether the Home
 * button opens Nuvio (and the phone setup that makes it), the Apps row's look, Now Playing, and, folded away,
 * the Home-button troubleshooting tools. Settings → Appearance and Menu & Features no longer carry launcher cards.
 */
@Composable
internal fun DefaultLauncherSettingsContent(initialFocusRequester: FocusRequester? = null) {
    val setup = rememberLauncherSetupState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Null on flavors without the on-device setup.
    val selfSetup = remember { LocalAdbSetupFactory.create(context) }
    var showSelfSetup by remember { mutableStateOf(false) }
    var setupRevision by remember { mutableIntStateOf(0) }
    val secureGranted = remember(setupRevision) { AccessibilityWatchdog.canWriteSecureSettings(context) }
    var keepOverride by remember(setupRevision) { mutableStateOf(AccessibilityWatchdog.isOptedIn(context)) }
    var troubleshooting by remember { mutableStateOf(false) }

    var appsRowShown by remember { mutableStateOf(AppsRowVisibility.shown(context)) }
    val tileShape = rememberAppTileShape()
    val nameMode = rememberAppNameMode()
    AppsRowBackdropStore.ensureLoaded(context)
    val showArtwork by AppsRowBackdropStore.showIcon.collectAsState()
    val wallpaper by AppsRowBackdropStore.wallpaper.collectAsState()
    var showWallpaperPicker by remember { mutableStateOf(false) }
    val background = when {
        wallpaper != null -> AppBackground.WALLPAPER
        showArtwork -> AppBackground.ARTWORK
        else -> AppBackground.GLOW
    }

    val iconPacks: IconPackSettingsViewModel = hiltViewModel()
    val iconPackState by iconPacks.uiState.collectAsStateWithLifecycle()
    var showIconPackDialog by remember { mutableStateOf(false) }
    val packName = iconPackState.selectedIconPackPackage?.let { selected ->
        iconPackState.installedIconPacks.firstOrNull { it.packageName == selected }?.name ?: selected
    }

    val nowPlayingCard by remember { LauncherNowPlayingSettings.cardOnHome(context) }.collectAsState()
    val playingDots by remember { LauncherNowPlayingSettings.playingDots(context) }.collectAsState()
    val playingInMenu by remember { LauncherNowPlayingSettings.playingAppInMenu(context) }.collectAsState()

    val homeWorks = com.nuvio.tv.core.launcher.LauncherSetup.isDefaultHome(context) || setup.isAccessibilityActive
    // Shield and Google TV ignore the Home role: asking for it only bounces the user out to the TV's own launcher.
    val roleIgnored = remember { com.nuvio.tv.core.launcher.DebuggingStatus.homeRoleIgnored(context) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LauncherPanelHeader(
            title = stringResource(R.string.settings_default_launcher),
            overline = stringResource(R.string.launcher_settings_overline)
        )

        LauncherSectionLabel(stringResource(R.string.launcher_settings_section_home))
        LauncherRow(
            label = stringResource(R.string.launcher_settings_home_button),
            icon = Icons.Default.Home,
            value = stringResource(if (homeWorks) R.string.launcher_settings_home_works else R.string.launcher_settings_home_not_set),
            onClick = {
                when {
                    selfSetup != null -> showSelfSetup = true
                    roleIgnored -> setup.openAccessibilitySettings()
                    else -> setup.requestDefaultHome()
                }
            },
            modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
        )
        if (selfSetup != null) {
            LauncherRow(
                label = stringResource(R.string.launcher_settings_phone_setup),
                icon = Icons.Default.PhoneAndroid,
                chevron = true,
                onClick = { showSelfSetup = true }
            )
        }

        LauncherSectionLabel(stringResource(R.string.launcher_settings_section_apps))
        // Per profile, unlike hiding the row in Content & Discovery (shared by profiles that use the main add-ons).
        LauncherToggleRow(
            label = stringResource(R.string.launcher_settings_apps_row_shown),
            icon = Icons.Default.Apps,
            checked = appsRowShown,
            onToggle = {
                appsRowShown = !appsRowShown
                AppsRowVisibility.set(context, appsRowShown)
            }
        )
        LauncherChoiceRow(
            label = stringResource(R.string.launcher_settings_tile_style),
            icon = Icons.Default.ViewModule,
            options = TILE_STYLES,
            selected = tileShape,
            optionLabel = { it.label() },
            onSelect = { AppTileShapeStore.set(context, it) }
        )
        if (tileShape.usesIcon && tileShape != AppTileShape.PILL) {
            LauncherChoiceRow(
                label = stringResource(R.string.launcher_settings_app_names),
                icon = Icons.Default.Title,
                options = AppNameMode.values().toList(),
                selected = nameMode,
                optionLabel = { it.label() },
                onSelect = { AppNameModeStore.set(context, it) }
            )
        }
        LauncherChoiceRow(
            label = stringResource(R.string.launcher_settings_app_background),
            icon = Icons.Default.Wallpaper,
            options = AppBackground.values().toList(),
            selected = background,
            optionLabel = { it.label() },
            onSelect = { choice ->
                when (choice) {
                    AppBackground.GLOW -> {
                        AppsRowBackdropStore.setShowIcon(context, false)
                        AppsRowBackdropStore.clearWallpaper(context)
                    }
                    AppBackground.ARTWORK -> {
                        AppsRowBackdropStore.setShowIcon(context, true)
                        AppsRowBackdropStore.clearWallpaper(context)
                    }
                    AppBackground.WALLPAPER -> showWallpaperPicker = true
                }
            }
        )
        if (wallpaper != null) {
            LauncherRow(
                label = stringResource(R.string.launcher_settings_wallpaper),
                icon = Icons.Default.Wallpaper,
                value = stringResource(R.string.launcher_settings_change),
                chevron = true,
                onClick = { showWallpaperPicker = true }
            )
        }
        LauncherRow(
            label = stringResource(R.string.appearance_icon_pack_row_title),
            icon = Icons.Default.Palette,
            value = packName ?: stringResource(R.string.launcher_settings_none),
            chevron = true,
            onClick = {
                iconPacks.refresh()
                showIconPackDialog = true
            }
        )

        LauncherSectionLabel(stringResource(R.string.launcher_settings_section_now_playing))
        LauncherToggleRow(
            label = stringResource(R.string.launcher_settings_now_playing_card),
            icon = Icons.Default.MusicNote,
            checked = nowPlayingCard,
            onToggle = { LauncherNowPlayingSettings.setCardOnHome(context, !nowPlayingCard) }
        )
        LauncherToggleRow(
            label = stringResource(R.string.launcher_settings_playing_dots),
            icon = Icons.Default.FiberManualRecord,
            checked = playingDots,
            onToggle = { LauncherNowPlayingSettings.setPlayingDots(context, !playingDots) }
        )
        LauncherToggleRow(
            label = stringResource(R.string.launcher_settings_playing_in_menu),
            icon = Icons.Default.Menu,
            checked = playingInMenu,
            onToggle = { LauncherNowPlayingSettings.setPlayingAppInMenu(context, !playingInMenu) }
        )

        LauncherSectionLabel(stringResource(R.string.launcher_settings_section_troubleshooting))
        LauncherRow(
            label = stringResource(R.string.launcher_settings_troubleshooting),
            icon = Icons.Default.Build,
            value = stringResource(if (troubleshooting) R.string.launcher_settings_hide else R.string.launcher_settings_show),
            onClick = { troubleshooting = !troubleshooting }
        )
        if (troubleshooting) {
            if (!roleIgnored) LauncherRow(
                label = stringResource(R.string.launcher_settings_home_choice),
                icon = Icons.Default.Home,
                value = stringResource(if (setup.isDefaultHome) R.string.launcher_settings_nuvio else R.string.launcher_settings_other),
                chevron = true,
                onClick = setup.requestDefaultHome
            )
            LauncherRow(
                label = stringResource(R.string.settings_open_home_settings),
                icon = Icons.Default.Settings,
                chevron = true,
                enabled = !setup.settingsUnavailable,
                onClick = setup.openHomeSettings
            )
            LauncherRow(
                label = stringResource(R.string.launcher_settings_override),
                icon = Icons.Default.Accessibility,
                value = stringResource(
                    when {
                        setup.isAccessibilityActive -> R.string.launcher_settings_on
                        setup.isAccessibilityEnabled -> R.string.launcher_settings_starting
                        else -> R.string.launcher_settings_off
                    }
                ),
                chevron = true,
                onClick = setup.openAccessibilitySettings
            )
            if (secureGranted) {
                LauncherToggleRow(
                    label = stringResource(R.string.launcher_settings_keep_override),
                    icon = Icons.Default.Lock,
                    checked = keepOverride,
                    onToggle = {
                        keepOverride = !keepOverride
                        AccessibilityWatchdog.setOptIn(context, keepOverride)
                    }
                )
            }
            if (selfSetup == null) {
                Text(
                    stringResource(R.string.self_setup_unavailable_build),
                    color = androidx.compose.ui.graphics.Color(0xFFF0B35A),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showSelfSetup && selfSetup != null) {
        LocalAdbSetupDialog(
            setup = selfSetup,
            onDismiss = { showSelfSetup = false; setupRevision++ },
            onFinished = { showSelfSetup = false; setupRevision++ }
        )
    }
    if (showWallpaperPicker) {
        PictureBrowserDialog(
            title = stringResource(R.string.apps_row_wallpaper_title),
            onDismiss = { showWallpaperPicker = false },
            onPicked = { uri ->
                showWallpaperPicker = false
                scope.launch {
                    if (!AppsRowBackdropStore.setWallpaper(context, uri)) {
                        Toast.makeText(context, R.string.apps_row_wallpaper_failed, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
    if (showIconPackDialog) {
        IconPackPickerDialog(
            installedPacks = iconPackState.installedIconPacks,
            selectedPackage = iconPackState.selectedIconPackPackage,
            isLoading = iconPackState.isLoadingIconPacks,
            onSelect = { pkg ->
                iconPacks.select(pkg)
                showIconPackDialog = false
            },
            onDismiss = { showIconPackDialog = false }
        )
    }
}

/** The order the Tile style row steps through. */
private val TILE_STYLES = listOf(
    AppTileShape.BANNER,
    AppTileShape.PILL,
    AppTileShape.CIRCLE,
    AppTileShape.ROUNDED_SQUARE,
    AppTileShape.SQUARE
)

@Composable
private fun AppTileShape.label(): String = stringResource(
    when (this) {
        AppTileShape.BANNER -> R.string.appearance_app_tile_shape_banner
        AppTileShape.PILL -> R.string.launcher_settings_tile_pill
        AppTileShape.CIRCLE -> R.string.appearance_app_tile_shape_circle
        AppTileShape.ROUNDED_SQUARE -> R.string.appearance_app_tile_shape_rounded_square
        AppTileShape.SQUARE -> R.string.appearance_app_tile_shape_square
    }
)

@Composable
private fun AppNameMode.label(): String = stringResource(
    when (this) {
        AppNameMode.FOCUSED -> R.string.launcher_settings_names_focused
        AppNameMode.ALWAYS -> R.string.launcher_settings_names_always
        AppNameMode.OFF -> R.string.launcher_settings_off
    }
)

@Composable
private fun AppBackground.label(): String = stringResource(
    when (this) {
        AppBackground.GLOW -> R.string.launcher_settings_background_glow
        AppBackground.ARTWORK -> R.string.launcher_settings_background_artwork
        AppBackground.WALLPAPER -> R.string.launcher_settings_wallpaper
    }
)
