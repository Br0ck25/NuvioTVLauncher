package com.nuvio.tv.music

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.util.knownText
import com.nuvio.tv.livetv.ui.plainError
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.util.tryRequestFocus
import kotlinx.coroutines.delay

private const val ASK_EVERY_MS = 3_000L

/** Signing in to Last.fm: a code to scan on a TV, its page opened on a phone, and the wait until it is allowed there. */
@Composable
internal fun MusicLastFmSignIn(onClose: () -> Unit, onSignedIn: (account: String) -> Unit) {
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val phone = rememberIsPhoneDevice()
    val signedIn by rememberUpdatedState(onSignedIn)
    val closeFocus = remember { FocusRequester() }
    var attempt by remember { mutableIntStateOf(0) }
    var url by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        closeFocus.tryRequestFocus()
    }
    LaunchedEffect(attempt) {
        url = null
        error = null
        val started = MusicScrobbler.startSignIn().getOrElse {
            error = plainError(context, it, context.getString(R.string.music_integrations_lastfm_rejected))
            return@LaunchedEffect
        }
        url = started.url
        if (phone) runCatching { links.openUri(started.url) }
        while (true) {
            delay(ASK_EVERY_MS)
            val account = MusicScrobbler.finishSignIn(context, started.token).getOrElse {
                url = null
                error = context.getString(R.string.music_drive_code_expired)
                return@LaunchedEffect
            } ?: continue
            signedIn(account)
            return@LaunchedEffect
        }
    }

    NuvioDialog(
        onDismiss = onClose,
        title = stringResource(R.string.music_integrations_lastfm),
        subtitle = stringResource(if (phone) R.string.music_lastfm_allow_here else R.string.music_lastfm_scan),
        suppressFirstKeyUp = false
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!phone) {
                MusicQrPaper(rememberMusicQr(url))
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text = error?.let { knownText(it) }
                    ?: stringResource(if (url == null) R.string.music_phone_starting else R.string.music_p2_waiting_for_approval),
                color = if (error != null) MusicPalette.error else MusicPalette.textSecondary,
                fontSize = MusicType.Small,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
        }
        MusicActions {
            MusicButton(
                icon = if (phone) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.QrCode2,
                label = stringResource(if (phone) R.string.music_lastfm_open else if (error != null) R.string.music_show_new_qr else R.string.music_new_qr),
                onClick = {
                    val page = url
                    if (phone && page != null) runCatching { links.openUri(page) } else attempt++
                }
            )
            MusicButton(
                icon = Icons.Default.Close,
                label = stringResource(R.string.action_cancel),
                modifier = Modifier.focusRequester(closeFocus),
                onClick = onClose
            )
        }
    }
}
