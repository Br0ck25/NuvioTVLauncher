package com.nuvio.tv.ui.screens.settings

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.launcher.DebuggingStatus
import com.nuvio.tv.core.launcher.DeviceAction
import com.nuvio.tv.core.launcher.HomeKeeper
import com.nuvio.tv.core.launcher.LauncherSelfSetup
import com.nuvio.tv.core.launcher.LocalAdbSetup
import com.nuvio.tv.core.launcher.friendlyError
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.NuvioMenuDialog
import com.nuvio.tv.ui.components.NuvioMenuRow
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** [short]: what it is called inside the menu of the TV's own launcher, where [label] would say the same four times. */
private enum class DeviceTool(val action: DeviceAction, val label: Int, val description: Int, val short: Int = label, val confirm: Int? = null) {
    CHECK_HOME(DeviceAction.CHECK_HOME, R.string.launcher_tool_check_home, R.string.launcher_tool_check_home_desc),
    GO_BACK(DeviceAction.RESTORE_ORIGINAL, R.string.launcher_tool_restore, R.string.launcher_tool_restore_desc),
    TURN_OFF(DeviceAction.DISABLE_STOCK, R.string.launcher_tool_disable_stock, R.string.launcher_tool_stock_off_desc, R.string.sentry_turn_off, R.string.launcher_tool_stock_off_confirm),
    REMOVE(DeviceAction.UNINSTALL_STOCK, R.string.launcher_tool_uninstall_stock, R.string.launcher_tool_uninstall_stock_desc, R.string.cd_remove, R.string.launcher_tool_stock_remove_confirm),
    TURN_ON(DeviceAction.ENABLE_STOCK, R.string.launcher_tool_enable_stock, R.string.launcher_tool_enable_stock_desc, R.string.sportsui_sx_turn_on)
}

/**
 * Settings → Launcher → Advanced Launcher Options: check Home, and the TV's own launcher, which Google TV and the Shield keep
 * sending Home to: go back to it, turn it off, remove it or turn it back on. They run on this TV through its own debugging
 * connection ([setup]), and need the phone setup to have paired once.
 */
@Composable
internal fun LauncherDeviceTools(setup: LocalAdbSetup) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canTurnOff = remember { DebuggingStatus.ownLauncherTools(context) }
    var open by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<DeviceTool?>(null) }
    // The tool that ran, and what it said (null while it runs).
    var result by remember { mutableStateOf<Pair<DeviceTool, String?>?>(null) }
    val off = remember(result) { DebuggingStatus.ownLauncherOff(context) }

    fun run(tool: DeviceTool) {
        result = tool to null
        scope.launch { result = tool to runDeviceTool(context, setup, tool.action) }
    }

    @Composable
    fun Tool(tool: DeviceTool, icon: ImageVector) = PageRow(
        label = stringResource(tool.label), icon = icon, description = stringResource(tool.description), chevron = true, onClick = { run(tool) }
    )
    Tool(DeviceTool.CHECK_HOME, Icons.Default.Home)
    if (!canTurnOff) Tool(DeviceTool.GO_BACK, Icons.Default.Restore) else PageRow(
        label = stringResource(R.string.launcher_tool_stock),
        icon = Icons.Default.Tv,
        description = stringResource(R.string.launcher_tool_stock_desc),
        value = stringResource(if (off) R.string.launcher_settings_off else R.string.launcher_settings_on),
        chevron = true,
        onClick = { open = true }
    )

    if (open) NuvioMenuDialog(title = stringResource(R.string.launcher_tool_stock), onDismiss = { open = false }, suppressFirstKeyUp = false) {
        (if (off) listOf(DeviceTool.TURN_ON, DeviceTool.GO_BACK) else listOf(DeviceTool.GO_BACK, DeviceTool.TURN_OFF, DeviceTool.REMOVE)).forEach { tool ->
            NuvioMenuRow(label = stringResource(tool.short), description = stringResource(tool.description), onClick = {
                open = false
                if (tool.confirm != null) confirming = tool else run(tool)
            })
        }
    }
    confirming?.let { tool ->
        NuvioMenuDialog(
            title = stringResource(tool.label),
            subtitle = tool.confirm?.let { stringResource(it) },
            onDismiss = { confirming = null },
            suppressFirstKeyUp = false
        ) {
            NuvioMenuRow(label = stringResource(R.string.launcher_tool_confirm), onClick = { confirming = null; run(tool) })
            NuvioMenuRow(label = stringResource(R.string.launcher_tool_cancel), onClick = { confirming = null })
        }
    }
    result?.let { (tool, message) ->
        NuvioDialog(onDismiss = { if (message != null) result = null }, title = stringResource(tool.label)) {
            Text(
                message ?: stringResource(R.string.launcher_tool_working),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextPrimary
            )
        }
    }
}

/** Runs one launcher tool on this TV and says how it went, in words for the user. */
internal suspend fun runDeviceTool(context: Context, setup: LocalAdbSetup, action: DeviceAction): String {
    val outcome = withTimeoutOrNull(RUN_TIMEOUT_MS) { HomeKeeper.withWirelessDebugging(context) { setup.run(action, null) } }
        ?: Result.failure(IllegalStateException("timed out"))
    return outcome.getOrElse {
        friendlyError(context, it) +
            if (LauncherSelfSetup.wasSetUpFromPhone(context)) "" else "\n\n" + context.getString(R.string.launcher_tool_needs_pairing)
    }
}

/** Long enough for the TV's "Allow debugging?" prompt to be answered on the remote. */
private const val RUN_TIMEOUT_MS = 7 * 60_000L // Fire TV can ask two questions first, 3 minutes each.
