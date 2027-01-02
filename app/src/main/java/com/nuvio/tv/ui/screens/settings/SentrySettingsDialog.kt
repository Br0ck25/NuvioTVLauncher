package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.diagnostics.SentryInitializer
import com.nuvio.tv.data.local.SentrySettingsDataStore
import com.nuvio.tv.livetv.crash.CrashCatcher
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.components.NuvioActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Asks whether crashes may be sent, and says what a report holds. [afterCrash]: asked because the app crashed, not from Settings. */
@Composable
internal fun SentrySettingsDialog(afterCrash: Boolean, onAnswer: (Boolean) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }

    NuvioDialog(
        onDismiss = { onAnswer(false) },
        title = stringResource(R.string.sentry_enable_dialog_title),
        subtitle = stringResource(if (afterCrash) R.string.sentry_ask_subtitle else R.string.advanced_sentry_reports_subtitle),
        width = 640.dp,
        suppressFirstKeyUp = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            SentryInfoSection(
                title = stringResource(R.string.sentry_sent_title),
                body = stringResource(R.string.sentry_sent_body)
            )
            SentryInfoSection(
                title = stringResource(R.string.sentry_not_sent_title),
                body = stringResource(R.string.sentry_not_sent_body)
            )
        }

        Spacer(modifier = Modifier.height(NuvioTheme.spacing.xs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NuvioActionButton(
                text = stringResource(R.string.iptv_setup_sync_not_now),
                onClick = { onAnswer(false) },
                modifier = Modifier.weight(1f).focusRequester(first),
                maxLines = 2
            )
            NuvioActionButton(
                text = stringResource(R.string.sentry_turn_on),
                onClick = { onAnswer(true) },
                modifier = Modifier.weight(1f),
                maxLines = 2
            )
        }
    }
}

/** After a crash, asks once whether crashes may be sent. It waits for Home, so it never covers a video or the profile page. */
@Composable
internal fun CrashReportsQuestion(navController: NavController) {
    if (!SentryInitializer.available) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { SentrySettingsDataStore(context.applicationContext) }
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ASK_AFTER_MS) // Home first; the crash catcher reads Android's own record meanwhile
        if (settings.isAnswered()) return@LaunchedEffect
        navController.currentBackStackEntryFlow.first { it.destination.route == Screen.Home.route }
        asking = withContext(Dispatchers.IO) { CrashCatcher.takeCrashed(context) }
    }
    if (asking) SentrySettingsDialog(afterCrash = true) { on ->
        asking = false
        scope.launch { settings.setEnabled(on) }
    }
}

private const val ASK_AFTER_MS = 5_000L

@Composable
private fun SentryInfoSection(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = NuvioTheme.colors.TextPrimary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary
        )
    }
}
