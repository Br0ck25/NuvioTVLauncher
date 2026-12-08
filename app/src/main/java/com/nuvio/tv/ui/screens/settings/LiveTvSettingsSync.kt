package com.nuvio.tv.ui.screens.settings

import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.livetv.ui.LiveTvSettingsViewModel
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.brandWordmarkResource
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/** A spinner and what's happening, while playlists, guides or On Demand are downloading. */
@Composable
internal fun LoadingLine(message: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.nuvio.tv.livetv.ui.LoadingSpinner()
        androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
    }
}

// ==================================================================== Google Drive sync

/** Collapsed to one line until selected; then shows sign-in, backup and restore. */
@Composable
internal fun DriveSyncCard(
    modifier: Modifier = Modifier,
    state: com.nuvio.tv.livetv.sync.DriveSyncState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onConnect: () -> Unit,
    onAutoSync: (Boolean) -> Unit,
    onBackUp: () -> Unit,
    onRestore: () -> Unit,
    onRestorePhone: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val context = LocalContext.current
    var restorePhoneOpen by remember { mutableStateOf(false) }
    val status = when {
        !state.available -> context.getString(R.string.iptv_settings_not_available_in_this_build)
        !state.connected -> context.getString(R.string.playback_afr_off)
        state.busy -> context.getString(R.string.iptv_settings_syncing)
        state.lastSyncMs > 0 -> context.getString(R.string.iptv_settings_last_synced_at, DateFormat.getTimeInstance(DateFormat.SHORT, context.settingsLocale).format(Date(state.lastSyncMs)))
        else -> context.getString(R.string.iptv_settings_on)
    }
    LiveSection(
        title = context.getString(R.string.iptv_settings_backup_sync),
        summary = context.getString(R.string.iptv_settings_drive_status, status),
        icon = Icons.Default.Backup,
        open = expanded,
        onToggle = onToggleExpanded,
        modifier = modifier
    ) {
        run {
            when {
                !state.available -> Text(
                    text = context.getString(R.string.iptv_settings_google_drive_sync_needs_to_be_set_up),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary
                )
                !state.connected -> {
                    Text(
                        text = context.getString(R.string.iptv_settings_your_playlists_guides_favorites_hidden_channels_and_live),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    SettingsActionRow(context.getString(R.string.iptv_settings_connect_google_drive), context.getString(R.string.iptv_settings_keeps_your_live_tv_setup_the_same_on), onClick = onConnect)
                }
                else -> {
                    SettingsActionRow(context.getString(R.string.iptv_settings_account_2), context.getString(R.string.iptv_settings_the_google_account_your_live_tv_setup_is), state.email ?: context.getString(R.string.iptv_settings_connected), onClick = {})
                    SettingsToggleRow(
                        context.getString(R.string.iptv_settings_sync_automatically),
                        context.getString(R.string.iptv_settings_back_up_changes_and_pick_up_changes_made),
                        state.autoSync,
                        { onAutoSync(!state.autoSync) }
                    )
                    SettingsActionRow(context.getString(R.string.iptv_settings_back_up_now_2), context.getString(R.string.iptv_settings_save_this_tv_s_setup_to_google_drive), onClick = onBackUp)
                    SettingsActionRow(context.getString(R.string.iptv_settings_restore_from_google_drive_2), context.getString(R.string.iptv_settings_replace_this_tv_s_setup_with_the_saved), onClick = onRestore)
                    SettingsActionRow(context.getString(R.string.iptv_settings_disconnect), context.getString(R.string.iptv_settings_stop_syncing_on_this_tv_your_backup_stays), onClick = onDisconnect)
                }
            }
            state.message?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
            }
            SettingsActionRow(
                context.getString(R.string.iptv_settings_restore_from_phone),
                context.getString(R.string.iptv_settings_restore_from_phone_hint),
                onClick = { restorePhoneOpen = true }
            )
            if (restorePhoneOpen) {
                RestoreFromPhoneDialog(
                    onDismiss = { restorePhoneOpen = false },
                    onBackup = { text -> onRestorePhone(text) }
                )
            }
        }
    }
}

@Composable
internal fun CloudSyncCard(
    modifier: Modifier = Modifier,
    state: com.nuvio.tv.livetv.sync.CloudSyncState,
    enabledParts: Set<com.nuvio.tv.livetv.sync.SyncPart>,
    onTogglePart: (com.nuvio.tv.livetv.sync.SyncPart) -> Unit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTurnOn: () -> Unit,
    driveAvailable: Boolean,
    onImportDrive: () -> Unit,
    onSyncNow: () -> Unit,
    onRecoverPlaylists: () -> Unit,
    onRestorePrevious: () -> Unit,
    onTurnOff: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val status = when {
        !state.signedIn -> context.getString(R.string.iptv_settings_sign_in_to_nuvio_to_use_it)
        !state.enabled -> context.getString(R.string.playback_afr_off)
        state.busy -> context.getString(R.string.iptv_settings_syncing)
        state.lastSyncMs > 0 -> context.getString(R.string.iptv_settings_last_synced_at, DateFormat.getTimeInstance(DateFormat.SHORT, context.settingsLocale).format(Date(state.lastSyncMs)))
        else -> context.getString(R.string.iptv_settings_on)
    }
    LiveSection(
        title = context.getString(R.string.iptv_settings_setup_sync),
        summary = status,
        icon = Icons.Default.Cloud,
        open = expanded,
        onToggle = onToggleExpanded,
        modifier = modifier
    ) {
        run {
            when {
                !state.signedIn -> Text(
                    text = context.getString(R.string.iptv_settings_sign_in_to_your_nuvio_account_settings_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary
                )
                !state.enabled -> {
                    Text(
                        text = context.getString(R.string.iptv_settings_your_playlists_including_their_logins_guides_favorites_sports),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    SettingsActionRow(context.getString(R.string.iptv_settings_turn_on), context.getString(R.string.iptv_settings_save_this_tv_s_setup_and_keep_every), onClick = onTurnOn)
                    SettingsActionRow(context.getString(R.string.iptv_settings_recover_playlists), context.getString(R.string.iptv_settings_recover_playlists_subtitle), onClick = onRecoverPlaylists)
                    if (driveAvailable) SettingsActionRow(context.getString(R.string.iptv_settings_import_from_google_drive_2), context.getString(R.string.iptv_settings_bring_your_google_drive_backup_over_to_this), onClick = onImportDrive)
                }
                else -> {
                    Text(
                        text = context.getString(R.string.iptv_settings_keeps_your_playlists_and_settings_the_same_on),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    SettingsActionRow(context.getString(R.string.iptv_settings_account_2), context.getString(R.string.iptv_settings_the_nuvio_sign_in_this_setup_follows), state.email ?: context.getString(R.string.iptv_settings_signed_in), onClick = {})
                    SubHeading(context.getString(R.string.iptv_settings_what_to_sync))
                    com.nuvio.tv.livetv.sync.SyncPart.values().forEach { part ->
                        val (title, description) = syncPartLabels(context, part)
                        SettingsToggleRow(title, description, part in enabledParts, { onTogglePart(part) })
                    }
                    SettingsActionRow(context.getString(R.string.iptv_settings_sync_now), context.getString(R.string.iptv_settings_changes_also_sync_by_themselves_a_few_seconds), onClick = onSyncNow)
                    SettingsActionRow(context.getString(R.string.iptv_settings_recover_playlists), context.getString(R.string.iptv_settings_recover_playlists_subtitle), onClick = onRecoverPlaylists)
                    SettingsActionRow(context.getString(R.string.iptv_settings_restore_earlier_copy), context.getString(R.string.iptv_settings_go_back_to_the_copy_saved_before_the), onClick = onRestorePrevious)
                    if (driveAvailable) SettingsActionRow(context.getString(R.string.iptv_settings_import_from_google_drive_2), context.getString(R.string.iptv_settings_bring_your_google_drive_backup_over_to_this), onClick = onImportDrive)
                    SettingsActionRow(context.getString(R.string.iptv_settings_turn_off_setup_sync), context.getString(R.string.iptv_settings_stop_syncing_on_this_tv_the_saved_copy), onClick = onTurnOff)
                    SettingsActionRow(context.getString(R.string.iptv_settings_delete_saved_setup), context.getString(R.string.iptv_settings_remove_the_saved_copy_and_stop_syncing), onClick = onDelete)
                }
            }
            state.message?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
            }
        }
    }
}

@Composable
internal fun DriveSignInDialog(prompt: com.nuvio.tv.livetv.sync.SignInPrompt, onCancel: () -> Unit) {
    val context = LocalContext.current
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { cancelFocus.requestFocus() }
    }
    // Same layout as Nuvio's other QR sign-ins (debrid, Simkl): instructions, QR code, then the code.
    val qrBitmap = remember(prompt.qrUrl) {
        runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(prompt.qrUrl, 420, margin = 1) }.getOrNull()
    }
    val shortUrl = prompt.url.removePrefix("https://").removePrefix("http://")
    NuvioDialog(onDismiss = onCancel, title = context.getString(R.string.iptv_settings_connect_google_drive), width = 560.dp) {
        Text(
            text = context.getString(R.string.iptv_settings_scan_the_qr_code_with_your_phone_or, shortUrl),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (qrBitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = context.getString(R.string.iptv_settings_qr_code),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(196.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        }
        Text(
            text = prompt.userCode,
            style = MaterialTheme.typography.displaySmall,
            color = NuvioTheme.colors.Secondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = shortUrl,
            style = MaterialTheme.typography.titleMedium,
            color = NuvioTheme.colors.TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = context.getString(R.string.iptv_settings_waiting_for_you_to_allow_access_this_screen),
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        SettingsDialogActionRow(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.Box(Modifier.focusRequester(cancelFocus)) {
                SettingsDialogActionButton(text = context.getString(R.string.action_cancel), onClick = onCancel)
            }
        }
    }
}

// ==================================================================== dialogs

/**
 * "Restore from your phone": the QR code opens a page on the home network where the phone's own
 * file picker (Google Drive, Downloads, Files…) chooses a Live TV backup .json and sends it here.
 * The TV validates and applies it; the server only runs while this dialog is open.
 */
@Composable
private fun RestoreFromPhoneDialog(onDismiss: () -> Unit, onBackup: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val closeFocus = remember { FocusRequester() }
    var handle by remember { mutableStateOf<com.nuvio.tv.livetv.crash.RestoreFromPhoneServer.Handle?>(null) }
    var noNetwork by remember { mutableStateOf(false) }
    var received by remember { mutableStateOf(false) }
    val pending = remember { MutableStateFlow<String?>(null) }
    val accentArgb = NuvioTheme.colors.Secondary.toArgb()
    val tvName = remember(context) {
        runCatching { android.provider.Settings.Global.getString(context.contentResolver, "device_name") }
            .getOrNull()?.takeIf { it.isNotBlank() } ?: android.os.Build.MODEL
            ?: context.getString(R.string.iptv_settings_your_tv)
    }
    val phoneTexts = remember(context, tvName) {
        com.nuvio.tv.livetv.crash.RestoreFromPhoneServer.Texts.from(context.resources, tvName)
    }
    androidx.compose.runtime.DisposableEffect(phoneTexts, accentArgb) {
        val h = com.nuvio.tv.livetv.crash.RestoreFromPhoneServer.start(
            texts = phoneTexts,
            accent = String.format(java.util.Locale.US, "#%06X", accentArgb and 0xFFFFFF)
        ) { body ->
            pending.value = body
            phoneTexts.received
        }
        handle = h
        noNetwork = h == null
        onDispose { h?.stop() }
    }
    LaunchedEffect(Unit) {
        pending.collect { body ->
            if (body != null) {
                received = true
                onBackup(body)
                delay(900)
                onDismiss()
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { closeFocus.requestFocus() }
    }
    val qrBitmap = remember(handle?.url) {
        handle?.url?.let { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(it, 420, margin = 1) }.getOrNull() }
    }
    NuvioDialog(onDismiss = onDismiss, title = context.getString(R.string.iptv_settings_restore_from_phone), width = 620.dp) {
        if (noNetwork) {
            Text(
                text = context.getString(R.string.iptv_settings_connect_this_tv_to_your_home_wi_fi),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                qrBitmap?.let {
                    androidx.compose.foundation.Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = context.getString(R.string.iptv_settings_qr_code),
                        modifier = Modifier.size(196.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                ) {
                    Text(
                        text = context.getString(R.string.iptv_settings_restore_phone_tv_steps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    handle?.url?.let {
                        Text(
                            text = context.getString(R.string.iptv_settings_phone_address, it.removePrefix("http://")),
                            style = MaterialTheme.typography.bodySmall,
                            color = NuvioTheme.colors.TextPrimary
                        )
                    }
                }
            }
            Text(
                text = if (received) context.getString(R.string.iptv_settings_restore_phone_received_tv)
                else context.getString(R.string.iptv_settings_restore_phone_waiting),
                style = MaterialTheme.typography.bodySmall,
                color = if (received) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        SettingsDialogActionRow(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.Box(Modifier.focusRequester(closeFocus)) {
                SettingsDialogActionButton(text = context.getString(R.string.action_close), onClick = onDismiss)
            }
        }
    }
}

/**
 * "Add from your phone": a QR code opens a page on the home network where a playlist link, an
 * Xtream login or an EPG link can be pasted on the phone. Whatever is sent is added right away
 * (the code in the address means only someone who can see this screen can use it).
 */
@Composable
internal fun AddFromPhoneDialog(viewModel: LiveTvSettingsViewModel, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val closeFocus = remember { FocusRequester() }
    var handle by remember { mutableStateOf<com.nuvio.tv.livetv.crash.AddFromPhoneServer.Handle?>(null) }
    var noNetwork by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf(listOf<String>()) }
    val logoRes = com.nuvio.tv.livetv.branding.LiveTvBranding.iptvWordmark(NuvioTheme.currentTheme.brandWordmarkResource)
    val accentArgb = NuvioTheme.colors.Secondary.toArgb()
    val phoneLocale = context.settingsLocale
    val tvName = remember(context) {
        runCatching { android.provider.Settings.Global.getString(context.contentResolver, "device_name") }
            .getOrNull()?.takeIf { it.isNotBlank() } ?: android.os.Build.MODEL
            ?: context.getString(R.string.iptv_settings_your_tv)
    }
    val phoneTexts = remember(context, tvName) {
        com.nuvio.tv.livetv.crash.AddFromPhoneServer.Texts.from(context.resources, tvName)
    }
    val logoBytes = remember(context, logoRes) {
        runCatching { context.resources.openRawResource(logoRes).use { it.readBytes() } }.getOrNull()
    }
    // The server holds immutable text/bytes only, so no Activity survives in its callbacks.
    val receiptTemplates = remember(context) {
        listOf(
            R.string.iptv_settings_1_s_guide,
            R.string.iptv_settings_added_1_s_it_s_loading_on_your,
            R.string.iptv_settings_added_playlist_guide,
            R.string.iptv_settings_playlist,
            R.string.iptv_settings_playlist_1_s,
            R.string.iptv_settings_tv_guide_1_s,
            R.string.iptv_settings_xtream_login_1_s,
            R.string.iptv_settings_stalker_portal_1_s,
            R.string.iptv_settings_1_s_and_its_guide
        ).associateWith { context.getString(it) }
    }
    androidx.compose.runtime.DisposableEffect(phoneTexts, phoneLocale, logoBytes, accentArgb, viewModel) {
        fun receipt(id: Int, vararg args: Any): String =
            String.format(phoneLocale, receiptTemplates.getValue(id), *args)
        val h = com.nuvio.tv.livetv.crash.AddFromPhoneServer.start(
            texts = phoneTexts,
            accent = String.format(java.util.Locale.US, "#%06X", accentArgb and 0xFFFFFF),
            logo = { logoBytes },
            // An uploaded guide is copied into the guide folder from the phone's stream, so a
            // large file is never held in memory. It is then read like any downloaded guide.
            onFile = { name, fileName, bytes ->
                val guideName = name.ifBlank {
                    fileName?.substringBeforeLast('.')?.ifBlank { null } ?: "EPG"
                }
                // The phone is waiting on this answer, so wait for the copy to finish rather than
                // replying before the guide is actually on the TV.
                val done = java.util.concurrent.CountDownLatch(1)
                var failure: String? = null
                viewModel.importEpgFile(guideName, fileName, bytes) { result ->
                    failure = result.exceptionOrNull()?.message
                    done.countDown()
                }
                done.await(5, java.util.concurrent.TimeUnit.MINUTES)
                if (failure == null) receipt(R.string.iptv_settings_tv_guide_1_s, guideName)
                else context.getString(R.string.iptv_phone_could_not_add)
            },
            onEntry = { e ->
            val line = when (e.kind) {
                "xtream" -> {
                    val name = e.name.ifBlank { "Xtream" }
                    viewModel.addXtream(name, e.server, e.username, e.password, importVod = e.includeVod, importLive = e.includeLive, epgUrl = e.epgUrl)
                    receipt(R.string.iptv_settings_xtream_login_1_s, name).let {
                        if (e.epgUrl.isNotBlank()) receipt(R.string.iptv_settings_1_s_and_its_guide, it) else it
                    }
                }
                "stalker" -> {
                    val name = e.name.ifBlank { "Stalker portal" }
                    val config = e.stalker ?: error("no portal")
                    viewModel.addStalker(name, config, importVod = e.includeVod, importLive = e.includeLive, epgUrl = e.epgUrl)
                    receipt(R.string.iptv_settings_stalker_portal_1_s, name).let {
                        if (e.epgUrl.isNotBlank()) receipt(R.string.iptv_settings_1_s_and_its_guide, it) else it
                    }
                }
                "epg" -> {
                    val name = e.name.ifBlank { "EPG" }
                    viewModel.addEpg(name, e.url)
                    receipt(R.string.iptv_settings_tv_guide_1_s, name)
                }
                // The file was stored by onFile above; this only reports the guide that was added.
                "epgfile" -> receipt(
                    R.string.iptv_settings_tv_guide_1_s,
                    e.fileName?.substringBeforeLast('.')?.ifBlank { null } ?: "EPG"
                )
                else -> {
                    val name = e.name.ifBlank { receipt(R.string.iptv_settings_playlist) }
                    // The guide link goes with the playlist (switched on for it only), like the TV's own form.
                    viewModel.addPlaylist(name, e.url, e.userAgent, epgUrl = e.epgUrl)
                    if (e.epgUrl.isNotBlank()) receipt(R.string.iptv_settings_added_playlist_guide, name) else receipt(R.string.iptv_settings_playlist_1_s, name)
                }
            }
            added = added + line
            receipt(R.string.iptv_settings_added_1_s_it_s_loading_on_your, line)
            }
        )
        handle = h
        noNetwork = h == null
        onDispose { h?.stop() }
    }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { closeFocus.requestFocus() }
    }
    val qrBitmap = remember(handle?.url) {
        handle?.url?.let { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(it, 420, margin = 1) }.getOrNull() }
    }
    NuvioDialog(onDismiss = onDismiss, title = context.getString(R.string.iptv_settings_add_from_your_phone), width = 620.dp) {
        if (noNetwork) {
            Text(
                text = context.getString(R.string.iptv_settings_connect_this_tv_to_your_home_wi_fi),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                qrBitmap?.let {
                    androidx.compose.foundation.Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = context.getString(R.string.iptv_settings_qr_code),
                        modifier = Modifier.size(196.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                ) {
                    Text(
                        text = context.getString(R.string.iptv_settings_1_put_your_phone_on_the_same_wi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    handle?.url?.let {
                        Text(
                            text = context.getString(R.string.iptv_settings_phone_address, it.removePrefix("http://")),
                            style = MaterialTheme.typography.bodySmall,
                            color = NuvioTheme.colors.TextPrimary
                        )
                    }
                }
            }
            Text(
                text = if (added.isEmpty()) context.getString(R.string.iptv_settings_waiting_for_your_phone_you_can_add_more)
                else context.getString(R.string.iptv_settings_added_items, added.joinToString(" · ")),
                style = MaterialTheme.typography.bodySmall,
                color = if (added.isEmpty()) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        SettingsDialogActionRow(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.Box(Modifier.focusRequester(closeFocus)) {
                SettingsDialogActionButton(text = if (added.isEmpty()) context.getString(R.string.action_close) else context.getString(R.string.iptv_settings_done), onClick = onDismiss)
            }
        }
    }
}

/**
 * "Find on network": lists the addresses on the home network that answer file sharing, as they
 * are found. Picking one fills the server box, and the share list can then be read from it.
 */
@Composable
internal fun SmbFindDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(com.nuvio.tv.livetv.record.NetworkSearchState()) }
    val first = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) {
        com.nuvio.tv.livetv.record.NetworkFolderFinder.search(context).collect { state = it }
    }
    NuvioDialog(onDismiss = onDismiss, title = context.getString(R.string.iptv_rec_smb_find_title), width = 620.dp) {
        Text(
            text = when {
                state.noNetwork -> context.getString(R.string.iptv_rec_smb_failed, "the TV isn't on a home network")
                state.vpnInTheWay -> context.getString(R.string.iptv_rec_smb_find_none) + " (a VPN is on)"
                state.found.isEmpty() -> context.getString(R.string.iptv_rec_smb_find_none)
                else -> context.getString(R.string.iptv_rec_smb_find_searching)
            },
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
        ) {
            itemsIndexed(state.found, key = { _, it -> it.host }) { i, computer ->
                SettingsActionRow(
                    title = computer.host,
                    subtitle = null,
                    onClick = { onPick(computer.host) },
                    modifier = if (i == 0) Modifier.focusRequester(first) else Modifier
                )
            }
        }
        SettingsDialogActionRow(horizontalAlignment = Alignment.CenterHorizontally) {
            SettingsDialogActionButton(text = context.getString(R.string.action_cancel), onClick = onDismiss)
        }
        // Focus the first result once one turns up, so a remote can reach it without scrolling.
        LaunchedEffect(state.found.isNotEmpty()) {
            if (state.found.isNotEmpty()) { androidx.compose.runtime.withFrameNanos { }; runCatching { first.requestFocus() } }
        }
        if (state.searching && state.found.isNotEmpty()) {
            Text(context.getString(R.string.iptv_rec_smb_find_searching), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
        }
    }
}

/**
 * The share's details typed on a phone and sent over: for a server "Find on network" can't see,
 * because it's on another network or keeps quiet. Shows a QR code and the address to open.
 */
@Composable
internal fun SmbPhoneDialog(onDismiss: () -> Unit, onDetails: (com.nuvio.tv.livetv.record.SmbPhoneServer.Details) -> Unit) {
    val context = LocalContext.current
    var handle by remember { mutableStateOf<com.nuvio.tv.livetv.record.SmbPhoneServer.Handle?>(null) }
    var received by remember { mutableStateOf<String?>(null) }
    var noNetwork by remember { mutableStateOf(false) }
    val closeFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val h = com.nuvio.tv.livetv.record.SmbPhoneServer.start(
            context.getString(R.string.iptv_storage_network_share)
        ) { details ->
            received = details.host
            onDetails(details)
        }
        handle = h
        noNetwork = h == null
        onDispose { h?.stop() }
    }
    val qrBitmap = remember(handle?.url) {
        handle?.url?.let { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(it, 420, margin = 1) }.getOrNull() }
    }
    LaunchedEffect(Unit) { runCatching { closeFocus.requestFocus() } }
    NuvioDialog(onDismiss = onDismiss, title = context.getString(R.string.iptv_rec_smb_phone_title), width = 640.dp) {
        if (noNetwork) {
            Text(
                text = context.getString(R.string.iptv_settings_connect_this_tv_to_your_home_wi_fi),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
        } else {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                qrBitmap?.let {
                    androidx.compose.foundation.Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = context.getString(R.string.iptv_settings_qr_code),
                        modifier = Modifier.size(196.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                ) {
                    Text(
                        text = context.getString(R.string.iptv_rec_smb_phone_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    handle?.url?.let {
                        Text(
                            text = context.getString(R.string.iptv_settings_phone_address, it.removePrefix("http://")),
                            style = MaterialTheme.typography.bodySmall,
                            color = NuvioTheme.colors.TextPrimary
                        )
                    }
                }
            }
            Text(
                text = received?.let { context.getString(R.string.iptv_rec_smb_phone_received, it) }
                    ?: context.getString(R.string.iptv_settings_waiting_for_your_phone_you_can_add_more),
                style = MaterialTheme.typography.bodySmall,
                color = if (received == null) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        SettingsDialogActionRow(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.Box(Modifier.focusRequester(closeFocus)) {
                SettingsDialogActionButton(text = context.getString(R.string.action_close), onClick = onDismiss)
            }
        }
    }
}
