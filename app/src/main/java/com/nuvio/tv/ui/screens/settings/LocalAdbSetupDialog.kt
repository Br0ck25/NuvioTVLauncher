package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.launcher.LauncherSelfSetup
import com.nuvio.tv.core.launcher.LocalAdbSetup
import com.nuvio.tv.core.launcher.PhonePairingSession
import com.nuvio.tv.core.launcher.SetupStep
import com.nuvio.tv.core.player.ExternalPlaybackKeepAliveService
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * The TV side of the phone setup: a QR code for the phone, and the progress the phone is driving. The steps and the
 * pairing code are on the phone, because the TV's own Settings screens cover this dialog while the user follows them.
 */
@Composable
internal fun LocalAdbSetupDialog(
    setup: LocalAdbSetup,
    onDismiss: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    // The server starts before first composition so the phone address is available immediately.
    val session = remember { PhonePairingSession(context, setup).also { it.startPhoneServer() } }
    DisposableEffect(session) {
        // While the user is in Settings flipping switches, Nuvio is in the background and the TV can freeze it,
        // which leaves the phone's request hanging. A foreground service prevents that.
        ExternalPlaybackKeepAliveService.start(context)
        onDispose {
            session.stop()
            ExternalPlaybackKeepAliveService.stop(context)
        }
    }
    val sessionState by session.state.collectAsStateWithLifecycle()
    // When the setup has finished, show it for a moment, then close and let the checklist refresh.
    LaunchedEffect(sessionState) {
        val done = sessionState as? PhonePairingSession.State.Done
        if (done != null && !done.tool) {
            kotlinx.coroutines.delay(2_500)
            onFinished()
        }
    }
    val running = sessionState is PhonePairingSession.State.Working
    val setUpBefore = remember { LauncherSelfSetup.wasSetUpFromPhone(context) }

    val progress = when (val s = sessionState) {
        is PhonePairingSession.State.Working -> stringResource(
            when (s.step) {
                SetupStep.ALLOW_ON_TV -> R.string.self_setup_step_allow
                SetupStep.HOME -> R.string.self_setup_step_home
                SetupStep.NOTIFICATIONS -> R.string.self_setup_step_notifications
                SetupStep.BACKGROUND -> R.string.self_setup_step_background
                SetupStep.CONNECT, null -> R.string.self_setup_step_connect
            }
        )
        PhonePairingSession.State.NeedsCode -> stringResource(R.string.self_setup_needs_code)
        is PhonePairingSession.State.Done -> if (s.tool) null else stringResource(R.string.self_setup_done)
        is PhonePairingSession.State.Failed -> stringResource(R.string.self_setup_failed, s.message)
        PhonePairingSession.State.Idle -> null
    }

    NuvioDialog(
        onDismiss = { if (!running) onDismiss() },
        title = stringResource(R.string.self_setup_dialog_title),
        width = 640.dp,
        contentPadding = 20.dp,
        contentSpacing = 14.dp
    ) {
        session.phoneUrl?.let { url ->
            val qr = remember(url) { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(url, 360) }.getOrNull() }
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                qr?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = stringResource(R.string.self_setup_scan_phone),
                        modifier = Modifier.size(132.dp).background(Color.White).padding(4.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.self_setup_scan_phone),
                        style = MaterialTheme.typography.titleMedium,
                        color = NuvioTheme.colors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.self_setup_dialog_steps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary
                    )
                    Text(
                        text = stringResource(R.string.self_setup_phone_hint, url),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary
                    )
                }
            }
        }
        progress?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                color = if (sessionState is PhonePairingSession.State.Failed) Color(0xFFF44336) else NuvioTheme.colors.TextPrimary
            )
        }
        // Already paired (or network debugging, allowed before): no phone needed to run it again.
        if (setUpBefore && !running) {
            Button(
                onClick = { session.submit(null) },
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.Secondary,
                    focusedContainerColor = NuvioTheme.colors.SecondaryVariant,
                    contentColor = NuvioTheme.colors.OnSecondary,
                    focusedContentColor = NuvioTheme.colors.OnSecondaryVariant
                ),
                shape = ButtonDefaults.shape(RoundedCornerShape(50)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.self_setup_run_again), modifier = Modifier.padding(vertical = NuvioTheme.spacing.xs))
            }
        }
    }
}
