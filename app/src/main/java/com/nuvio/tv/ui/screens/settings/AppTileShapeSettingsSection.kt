@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.AppTileShape
import com.nuvio.tv.core.apps.AppTileShapeStore
import com.nuvio.tv.core.apps.rememberAppTileShape
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
private fun AppTileShape.label(): String = stringResource(
    when (this) {
        AppTileShape.BANNER -> R.string.appearance_app_tile_shape_banner
        AppTileShape.ROUNDED_SQUARE -> R.string.appearance_app_tile_shape_rounded_square
        AppTileShape.CIRCLE -> R.string.appearance_app_tile_shape_circle
        AppTileShape.SQUARE -> R.string.appearance_app_tile_shape_square
    }
)

/**
 * Launcher: the "App tiles" card (shape, icon background, wallpaper) in Settings -> Appearance (next to the icon pack). Own file, like
 * [IconPackSettingsSection]; ThemeSettingsScreen makes the one call.
 */
@Composable
fun AppTileShapeSettingsSection() {
    val context = LocalContext.current
    val current = rememberAppTileShape()
    var showDialog by remember { mutableStateOf(false) }

    SettingsGroupCard(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.appearance_app_tile_shape_title),
        subtitle = stringResource(R.string.appearance_app_tile_shape_subtitle)
    ) {
        SettingsActionRow(
            title = stringResource(R.string.appearance_app_tile_shape_row_title),
            subtitle = stringResource(R.string.appearance_app_tile_shape_row_subtitle),
            value = current.label(),
            onClick = { showDialog = true }
        )
        AppsRowBackdropOptions()
    }

    if (showDialog) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocusAfterFrames() }
        NuvioDialog(
            onDismiss = { showDialog = false },
            title = stringResource(R.string.appearance_app_tile_shape_dialog_title),
            subtitle = stringResource(R.string.appearance_app_tile_shape_dialog_subtitle),
            width = 520.dp,
            suppressFirstKeyUp = false,
            scrollContent = true
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                AppTileShape.values().forEach { option ->
                    val selected = option == current
                    ShapeOptionRow(
                        shape = option,
                        isSelected = selected,
                        onClick = {
                            AppTileShapeStore.set(context, option)
                            showDialog = false
                        },
                        modifier = if (selected) Modifier.focusRequester(focus) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun ShapeOptionRow(
    shape: AppTileShape,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            },
        colors = CardDefaults.colors(
            containerColor = if (isSelected) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        shape = CardDefaults.shape(RoundedCornerShape(10.dp)),
        scale = CardDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NuvioTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            // A small preview of the shape.
            val previewShape = when (shape) {
                AppTileShape.BANNER -> RoundedCornerShape(6.dp)
                AppTileShape.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
                AppTileShape.CIRCLE -> CircleShape
                AppTileShape.SQUARE -> RectangleShape
            }
            Box(Modifier.size(width = 56.dp, height = 40.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .then(if (shape == AppTileShape.BANNER) Modifier.size(width = 56.dp, height = 32.dp) else Modifier.size(34.dp))
                        .clip(previewShape)
                        .background(NuvioTheme.colors.TextSecondary.copy(alpha = 0.55f))
                )
            }
            Text(
                text = shape.label(),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) NuvioTheme.colors.Primary else NuvioTheme.colors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.cd_selected),
                    tint = NuvioTheme.colors.Primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
