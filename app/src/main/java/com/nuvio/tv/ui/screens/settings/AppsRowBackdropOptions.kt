@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.AppsRowBackdropStore
import kotlinx.coroutines.launch

/**
 * Launcher: the Apps-row background options, shown in the App tiles card under the tile shape row:
 * a "Show icon background" switch and a wallpaper of the user's own, chosen in our own D-pad picture browser (PictureBrowserDialog). Own file; AppTileShapeSettingsSection makes the one call.
 */
@Composable
fun AppsRowBackdropOptions() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    AppsRowBackdropStore.ensureLoaded(context)
    val showIcon by AppsRowBackdropStore.showIcon.collectAsState()
    val wallpaper by AppsRowBackdropStore.wallpaper.collectAsState()

    var showPicker by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsToggleRow(
            title = stringResource(R.string.apps_row_icon_background_title),
            subtitle = stringResource(R.string.apps_row_icon_background_subtitle),
            checked = showIcon,
            onToggle = { AppsRowBackdropStore.setShowIcon(context, !showIcon) }
        )
        SettingsActionRow(
            title = stringResource(R.string.apps_row_wallpaper_title),
            subtitle = stringResource(R.string.apps_row_wallpaper_subtitle),
            value = stringResource(if (wallpaper != null) R.string.apps_row_wallpaper_set else R.string.apps_row_wallpaper_none),
            onClick = { showPicker = true }
        )
        if (wallpaper != null) {
            SettingsActionRow(
                title = stringResource(R.string.apps_row_wallpaper_remove),
                subtitle = null,
                onClick = { AppsRowBackdropStore.clearWallpaper(context) }
            )
        }
    }

    if (showPicker) {
        PictureBrowserDialog(
            title = stringResource(R.string.apps_row_wallpaper_title),
            onDismiss = { showPicker = false },
            onPicked = { uri ->
                showPicker = false
                scope.launch {
                    if (!AppsRowBackdropStore.setWallpaper(context, uri)) {
                        Toast.makeText(context, R.string.apps_row_wallpaper_failed, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}
