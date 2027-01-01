package com.nuvio.tv.livetv.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.PlaylistSource
import com.nuvio.tv.ui.components.NuvioMenuDialog
import com.nuvio.tv.ui.components.NuvioMenuRow
import com.nuvio.vpn.android.VpnIptvBypass
import com.nuvio.vpn.android.VpnPlaybackProtection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Why there are no channels at all: each playlist's own reason, in plain words. Empty when none failed. */
internal fun guideTroubleReasons(context: Context, playlists: List<PlaylistSource>): List<String> {
    val failed = playlists.filter { it.liveEnabled && !it.sportsOnly && !it.lastError.isNullOrBlank() }
    return failed.map { playlist ->
        val why = plainProblem(context, playlist.lastError) ?: context.getString(R.string.iptv_repository_status_generic_error)
        if (playlists.size == 1) why else context.getString(R.string.guide_trouble_reason, playlist.name, why)
    }
}

/** The guide without channels: says why they didn't load, with a menu to try again or send a report. */
internal class GuideTrouble(private val reasons: List<String>, private val vpnInTheWay: Boolean) {
    var menuOpen by mutableStateOf(false)

    /** OK on the empty guide. False when nothing failed, and there is nothing to offer. */
    fun open(): Boolean {
        if (reasons.isNotEmpty()) menuOpen = true
        return reasons.isNotEmpty()
    }

    @Composable
    fun NothingHere() {
        if (reasons.isEmpty()) EmptyGuideMessage(
            title = stringResource(R.string.iptv_guide_no_channels_in_this_group),
            body = stringResource(R.string.iptv_gx_empty_group),
            action = null
        ) else EmptyGuideMessage(
            title = stringResource(R.string.guide_trouble_title),
            body = (reasons.take(2) + listOfNotNull(stringResource(R.string.guide_trouble_vpn).takeIf { vpnInTheWay })).joinToString("\n"),
            action = stringResource(R.string.guide_trouble_press_ok),
            button = stringResource(R.string.guide_trouble_options),
            onAction = { open() }
        )
    }
}

/** Remembers what went wrong with the playlists while there are no channels, and draws its menu while open. */
@Composable
internal fun rememberGuideTrouble(viewModel: LiveTvViewModel, onOpenSettings: () -> Unit): GuideTrouble {
    val context = LocalContext.current
    val playlists by viewModel.playlistList.collectAsStateWithLifecycle()
    val channels by viewModel.repository.channels.collectAsStateWithLifecycle()
    val reasons = remember(playlists, channels.isEmpty()) { if (channels.isEmpty()) guideTroubleReasons(context, playlists) else emptyList() }
    val vpnInTheWay by produceState(false, reasons) {
        value = reasons.isNotEmpty() && withContext(Dispatchers.IO) { VpnPlaybackProtection.isOn() && !VpnIptvBypass.enabled(context) }
    }
    val trouble = remember(reasons, vpnInTheWay) { GuideTrouble(reasons, vpnInTheWay) }
    var reporting by remember { mutableStateOf(false) }
    if (trouble.menuOpen) {
        val close = { trouble.menuOpen = false }
        NuvioMenuDialog(stringResource(R.string.guide_trouble_title), onDismiss = close) {
            NuvioMenuRow(stringResource(R.string.launcher_safe_mode_try_again), onClick = { close(); viewModel.repository.refreshAll() })
            NuvioMenuRow(stringResource(R.string.send_report_title), onClick = { close(); reporting = true })
            NuvioMenuRow(stringResource(R.string.mui_live_tv_settings), onClick = { close(); onOpenSettings() })
        }
    }
    if (reporting) LoadReportDialog(onDismiss = { reporting = false })
    return trouble
}
