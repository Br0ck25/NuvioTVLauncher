@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The Home gear panel's main page, laid out like Google TV's quick settings: the date and time with an "All settings"
 * button on top, then tiles two to a line. Each tile opens the matching Android settings page (the same pages
 * Google TV's own tiles lead to) or one of the launcher's own pages (Apps, Nuvio settings).
 */
@Composable
internal fun HomeQuickSettingsPanel(
    firstFocus: FocusRequester,
    onOpenApps: () -> Unit,
    onOpenNuvioSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ambient = com.nuvio.tv.ui.screens.ambient.LocalAmbientIdleController.current
    // Android TV has no public page for some of these (Bluetooth, Screensaver), and where two apps answer one
    // (Sound, Display) a chooser would pop up: try the TV Settings app first, then any app, then the main Settings
    // page, so a tile always leads somewhere.
    fun openSystem(action: String) {
        for (candidate in listOf(action, Settings.ACTION_SETTINGS)) {
            for (pkg in listOf(TV_SETTINGS_PACKAGE, null)) {
                try {
                    val intent = Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (pkg != null) intent.setPackage(pkg)
                    // Some TVs (Shield) answer a page they don't have with Android's "Can't find an app" box
                    // instead of an error: treat that as not there, and try the next way.
                    val target = context.packageManager.resolveActivity(intent, 0)?.activityInfo
                    if (target != null && target.name.endsWith("ResolverActivity")) continue
                    context.startActivity(intent)
                    onDismiss()
                    return
                } catch (_: ActivityNotFoundException) {
                } catch (_: SecurityException) {
                }
            }
        }
    }

    // The clock moves on while the panel is open.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = System.currentTimeMillis()
        }
    }
    val timeText = remember(now) { formatQuickSettingsTime(context, now) }
    val dateText = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(now)) }
    val audioOutput = remember(now) { activeAudioOutputName(context) }
    val googleHomePanel = remember { googleHomePanelIntent(context) }
    val audioOutputPicker = remember { audioOutputPickerIntent(context) }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                // The weather to the right of the date (the same reading as under Home's clock).
                // A thin divider and the weather in the clock's white keep it a separate item from the date.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(dateText, style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextSecondary)
                    if (HomeWeather.now.collectAsState().value != null) {
                        Box(Modifier.width(1.dp).height(16.dp).background(NuvioTheme.colors.TextSecondary.copy(alpha = 0.35f)))
                    }
                    HomeWeatherInline()
                }
                Text(timeText, style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary)
            }
            // "All settings" shows only while the gear has the highlight, as on Google TV.
            var gearFocused by remember { mutableStateOf(false) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickSettingsAllButton(
                    modifier = Modifier.onFocusChanged { gearFocused = it.hasFocus },
                    onClick = { openSystem(Settings.ACTION_SETTINGS) }
                )
                Text(
                    stringResource(R.string.quick_settings_all_settings),
                    style = MaterialTheme.typography.labelSmall,
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.alpha(if (gearFocused) 1f else 0f)
                )
            }
        }
        val tiles = listOf(
            QuickTile(Icons.Default.Apps, stringResource(R.string.apps_title), null, onClick = onOpenApps),
            QuickTile(Icons.Default.Home, stringResource(R.string.home_drawer_nuvio_settings), null) {
                // Opens Settings on its Launcher section.
                com.nuvio.tv.launcher.SettingsCategoryLaunch.pending.value = com.nuvio.tv.ui.screens.settings.SettingsCategory.DEFAULT_LAUNCHER
                onDismiss(); onOpenNuvioSettings()
            },
            QuickTile(Icons.Default.VideoLibrary, stringResource(R.string.quick_settings_library), null) {
                onDismiss(); onOpenLibrary()
            },
            // Starts Nuvio's own screensaver (the artwork one); with it switched off, opens its settings instead.
            QuickTile(Icons.Default.Wallpaper, stringResource(R.string.quick_settings_screensaver), null, art = true) {
                val saver = ambient
                onDismiss()
                if (saver != null && saver.enabled) saver.show() else {
                    com.nuvio.tv.launcher.SettingsCategoryLaunch.pending.value = com.nuvio.tv.ui.screens.settings.SettingsCategory.APPEARANCE
                    onOpenNuvioSettings()
                }
            },
            QuickTile(Icons.Default.SettingsEthernet, stringResource(R.string.quick_settings_network), null) { openSystem(Settings.ACTION_WIFI_SETTINGS) },
            QuickTile(Icons.Default.Bluetooth, stringResource(R.string.quick_settings_bluetooth), null) { openSystem(Settings.ACTION_BLUETOOTH_SETTINGS) },
            QuickTile(Icons.Default.Tv, stringResource(R.string.quick_settings_display), null) { openSystem(Settings.ACTION_DISPLAY_SETTINGS) },
            // The TV's own output picker (speakers, HDMI, Bluetooth headphones) where it has one, else Display & Sound.
            QuickTile(Icons.Default.VolumeUp, stringResource(R.string.quick_settings_audio_output), audioOutput) {
                val picker = audioOutputPicker
                if (picker != null && runCatching { context.startActivity(picker) }.isSuccess) onDismiss()
                else openSystem(Settings.ACTION_SOUND_SETTINGS)
            },
            QuickTile(Icons.Default.Accessibility, stringResource(R.string.quick_settings_accessibility), null) { openSystem(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            // Google TV's own Google Home panel (smart home devices), where the TV has one; as Projectivy does.
            googleHomePanel?.let { panel ->
                QuickTile(Icons.Default.Lightbulb, stringResource(R.string.quick_settings_google_home), null) {
                    runCatching { context.startActivity(panel) }
                    onDismiss()
                }
            },
        ).filterNotNull()
        tiles.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { colIndex, tile ->
                    QuickSettingsTile(
                        tile,
                        Modifier.weight(1f).then(if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private const val TV_SETTINGS_PACKAGE = "com.android.tv.settings"

private class QuickTile(val icon: ImageVector, val label: String, val value: String?, val art: Boolean = false, val onClick: () -> Unit)

/** Google TV's Quick Settings look: rounded frosted tiles that turn white with dark text when focused. */
@Composable
private fun QuickSettingsTile(tile: QuickTile, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Card(
        onClick = tile.onClick,
        modifier = modifier,
        shape = CardDefaults.shape(shape),
        colors = CardDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF0E2433)
        ),
        border = CardDefaults.border(focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = 1.03f)
    ) {
        Box(Modifier.fillMaxWidth().height(52.dp)) {
            if (tile.art) ScreensaverTileArt(Modifier.matchParentSize())
            Row(
                Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(tile.icon, contentDescription = null, tint = LocalContentColor.current, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(tile.label, style = MaterialTheme.typography.titleSmall, color = LocalContentColor.current, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    tile.value?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = LocalContentColor.current.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** The Screensaver tile's picture, as on Google TV: a moon at the right and low hills along the bottom, clear of the label. */
@Composable
private fun ScreensaverTileArt(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(Color.White.copy(alpha = 0.45f), radius = h * 0.13f, center = androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.38f))
        fun hills(top: Float, phase: Float, color: Color) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * top)
                val steps = 24
                for (i in 0..steps) {
                    val x = w * i / steps
                    val y = h * top + h * 0.05f * kotlin.math.sin((i.toFloat() / steps) * 6.28f * 1.5f + phase)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path, color)
        }
        hills(0.86f, 0f, Color(0xFF6FB6E0).copy(alpha = 0.5f))
        hills(0.92f, 2f, Color(0xFF9AD0F0).copy(alpha = 0.55f))
    }
}

@Composable
private fun QuickSettingsAllButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = CardDefaults.shape(CircleShape),
        colors = CardDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF0E2433)
        ),
        border = CardDefaults.border(focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = 1.05f)
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.Settings,
                contentDescription = stringResource(R.string.quick_settings_all_settings),
                tint = LocalContentColor.current,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun formatQuickSettingsTime(context: Context, millis: Long): String {
    val pattern = if (LauncherClockFormat.is24(context)) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

/** Android TV's audio output picker (TV system UI, Android 12+), or null where the TV doesn't have it. */
private fun audioOutputPickerIntent(context: Context): Intent? = runCatching {
    Intent().setClassName("com.android.systemui", "com.android.systemui.media.dialog.tv.TvMediaOutputDialogActivity")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .takeIf { context.packageManager.resolveActivity(it, 0) != null }
}.getOrNull()

/** Google TV's Google Home panel, or null where the TV doesn't have it. */
private fun googleHomePanelIntent(context: Context): Intent? = runCatching {
    Intent().setClassName("com.google.android.apps.tv.dreamx", "com.google.android.libraries.tv.smarthome.core.SmartHomeMainActivity")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .takeIf { context.packageManager.resolveActivity(it, 0) != null }
}.getOrNull()

/** What the sound is going to now ("HDMI", a Bluetooth speaker's name…), or null for the TV's own speakers. */
internal fun activeAudioOutputName(context: Context): String? = runCatching {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val devices = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val external = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            it.type == AudioDeviceInfo.TYPE_HDMI_ARC || it.type == AudioDeviceInfo.TYPE_HDMI_EARC ||
            it.type == AudioDeviceInfo.TYPE_HDMI
    }
    external?.productName?.toString()?.takeIf { it.isNotBlank() }
}.getOrNull()
