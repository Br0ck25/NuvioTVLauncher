@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.AppIconChooser
import com.nuvio.tv.core.apps.IconChoice
import com.nuvio.tv.core.apps.IconPackEntry
import com.nuvio.tv.core.apps.IconPackInfo
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.ui.screens.settings.PictureBrowserDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch

/**
 * "Change icon" for one app: follow the icon pack, use the app's own icon, pick an image from the in-app picture browser, or pick any
 * icon from an installed icon pack. From a pack's icons, the whole pack can also be made the pack for every app.
 */
@Composable
fun AppIconChoiceDialog(app: InstalledApp, chooser: AppIconChooser, onDismiss: () -> Unit) {
    var packs by remember { mutableStateOf<List<IconPackInfo>?>(null) }
    var openPack by remember { mutableStateOf<IconPackInfo?>(null) }
    LaunchedEffect(Unit) { packs = runCatching { chooser.loadPacks() }.getOrDefault(emptyList()) }

    // An image of the user's own, from a file manager.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPictures by remember { mutableStateOf(false) }
    val chooseImage = { showPictures = true }

    // The app's own dialog look, like the app's menu this was opened from.
    // Back from a pack's icons returns to the list of packs; from the list it closes the dialog.
    NuvioDialog(onDismiss = { if (openPack != null) openPack = null else onDismiss() }, title = app.label, width = 560.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val pack = openPack
            if (pack == null) {
                PackList(
                    packs = packs,
                    onFollowPack = { chooser.choose(null); onDismiss() },
                    onSystemIcon = { chooser.choose(IconChoice.SYSTEM); onDismiss() },
                    onChooseImage = chooseImage,
                    onOpenPack = { openPack = it },
                    onClose = onDismiss
                )
            } else {
                PackIcons(
                    pack = pack,
                    chooser = chooser,
                    onPick = { drawable -> chooser.choose(IconChoice.fromPack(pack.packageName, drawable)); onDismiss() },
                    onUseForAll = { chooser.setGlobalPack(pack.packageName); onDismiss() }
                )
            }
        }
    }

    if (showPictures) {
        PictureBrowserDialog(
            title = stringResource(R.string.app_menu_icon_custom),
            onDismiss = { showPictures = false },
            onPicked = { uri ->
                showPictures = false
                scope.launch {
                    if (chooser.chooseImage(uri)) onDismiss()
                    else Toast.makeText(context, R.string.app_menu_icon_custom_failed, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
private fun ColumnScope.PackList(
    packs: List<IconPackInfo>?,
    onFollowPack: () -> Unit,
    onSystemIcon: () -> Unit,
    onChooseImage: () -> Unit,
    onOpenPack: (IconPackInfo) -> Unit,
    onClose: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    Button(colors = appMenuButtonColors(), onClick = onFollowPack, modifier = Modifier.fillMaxWidth().focusRequester(first)) {
        Text(stringResource(R.string.app_menu_icon_default))
    }
    Button(colors = appMenuButtonColors(), onClick = onSystemIcon, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.app_menu_icon_system))
    }
    Button(colors = appMenuButtonColors(), onClick = onChooseImage, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.app_menu_icon_custom))
    }
    Text(
        stringResource(R.string.app_menu_icon_packs),
        style = MaterialTheme.typography.labelLarge,
        color = NuvioTheme.colors.TextSecondary,
        modifier = Modifier.padding(top = 6.dp)
    )
    when {
        packs == null -> LoadingIndicator()
        packs.isEmpty() -> Text(
            stringResource(R.string.app_menu_no_icon_packs),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        // Shrinks to the room left, so the Close button below is never cut off.
        else -> LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(packs, key = { it.packageName }) { pack ->
                Button(colors = appMenuButtonColors(), onClick = { onOpenPack(pack) }, modifier = Modifier.fillMaxWidth()) {
                    Text(pack.name, maxLines = 1)
                }
            }
        }
    }
    Button(colors = appMenuButtonColors(), onClick = onClose, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(stringResource(R.string.self_setup_close))
    }
}

/**
 * One pack's icons. "Use for all apps" sits at the top right, so it is reachable without scrolling past every icon;
 * the grid takes the room that is left, so nothing is cut off; Back returns to the list of packs.
 */
@Composable
private fun ColumnScope.PackIcons(
    pack: IconPackInfo,
    chooser: AppIconChooser,
    onPick: (String) -> Unit,
    onUseForAll: () -> Unit
) {
    var icons by remember(pack.packageName) { mutableStateOf<List<IconPackEntry>?>(null) }
    LaunchedEffect(pack.packageName) { icons = runCatching { chooser.loadIcons(pack.packageName) }.getOrDefault(emptyList()) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            pack.name,
            style = MaterialTheme.typography.titleMedium,
            color = NuvioTheme.colors.TextSecondary,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Button(colors = appMenuButtonColors(), onClick = onUseForAll) {
            Text(stringResource(R.string.app_menu_apply_pack_to_all_short), maxLines = 1)
        }
    }
    val loaded = icons
    val firstIcon = remember(pack.packageName) { FocusRequester() }
    when {
        loaded == null -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
        loaded.isEmpty() -> Text(
            stringResource(R.string.app_menu_no_icon_packs),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        else -> {
            LaunchedEffect(pack.packageName) { runCatching { firstIcon.requestFocus() } }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(112.dp),
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                // Room for the focus ring at the edges.
                contentPadding = PaddingValues(4.dp)
            ) {
                items(loaded.size, key = { loaded[it].drawableName }) { index ->
                    val entry = loaded[index]
                    Surface(
                        onClick = { onPick(entry.drawableName) },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f),
                            focusedContainerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f)
                        ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                        border = ClickableSurfaceDefaults.border(
                            focusedBorder = Border(BorderStroke(3.dp, NuvioTheme.colors.FocusRing), shape = RoundedCornerShape(10.dp))
                        ),
                        modifier = Modifier.fillMaxWidth().height(72.dp)
                            .then(if (index == 0) Modifier.focusRequester(firstIcon) else Modifier)
                    ) {
                        Box(Modifier.fillMaxWidth().height(72.dp).padding(6.dp), contentAlignment = Alignment.Center) {
                            Image(
                                bitmap = entry.icon,
                                contentDescription = entry.drawableName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 100.dp, height = 60.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
