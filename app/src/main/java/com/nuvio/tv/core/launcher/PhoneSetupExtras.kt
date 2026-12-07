package com.nuvio.tv.core.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.nuvio.tv.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * First run, set up from the phone: the TV's first screen is the phone's QR code, and the phone carries on after the
 * TV's part is done. It offers Nuvio sign-in (the link the TV's sign-in screen would show as a QR code, opened right
 * on the phone; or Skip), then "You're all set" with optional extras: speed up the app now, check what this TV can
 * play, and test the internet speed. The page and server are [PhonePairingSession] / [LauncherSetupPage].
 */
internal object PhoneSetupHost {
    private var session: PhonePairingSession? = null
    /** The phone's page is open, so the phone carries on with sign-in and the TV waits ([PhoneSignInBridge]). */
    val active = MutableStateFlow(false)
    private var watchdog: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The first-run session, started once. Null where the on-device setup isn't available. */
    fun start(context: Context): PhonePairingSession? = synchronized(this) {
        session?.let { return it }
        val setup = LocalAdbSetupFactory.create(context) ?: return null
        val s = PhonePairingSession(context, setup, firstRun = true).also { it.startPhoneServer() }
        session = s
        active.value = true
        // The page can run tools on this TV, so it doesn't stay open on the network for good: it closes once nobody
        // has used it for a while after the TV's part is done.
        watchdog = scope.launch {
            while (true) {
                delay(60_000)
                if (s.idleForMs() > IDLE_CLOSE_MS) {
                    stop()
                    break
                }
            }
        }
        s
    }

    fun stop() = synchronized(this) {
        watchdog?.cancel()
        session?.stop()
        session = null
        active.value = false
    }

    private const val IDLE_CLOSE_MS = 15 * 60_000L
}

/**
 * Nuvio sign-in, from the phone. The TV's sign-in screen publishes its sign-in link here ([Hook], one line in
 * AuthQrSignInScreen) and takes the phone's Skip back from here.
 */
internal object PhoneSignInBridge {
    /** The link the sign-in QR code holds, while the sign-in screen is up. */
    val url = MutableStateFlow<String?>(null)
    val signedIn = MutableStateFlow(false)
    /** The sign-in screen is the first-run one, where Skip carries on to Home. */
    val skippable = MutableStateFlow(false)
    private val skips = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun skip(): Boolean = skippable.value && skips.tryEmit(Unit)

    /** Called by the sign-in screen with its link and state; [onSkip] is the screen's own "continue without". */
    @Composable
    fun Hook(link: String?, isSignedIn: Boolean, firstRun: Boolean, onSkip: () -> Unit) {
        val skip by rememberUpdatedState(onSkip)
        url.value = link
        signedIn.value = isSignedIn
        skippable.value = firstRun
        DisposableEffect(Unit) {
            onDispose {
                url.value = null
                skippable.value = false
            }
        }
        LaunchedEffect(Unit) { skips.collect { skip() } }
        // First run set up from the phone: the phone is where the sign-in is, so the TV says so instead of showing its
        // own QR code (still there underneath, for "Sign in on this TV instead" or Back).
        val phoneActive by PhoneSetupHost.active.collectAsState()
        var onTv by rememberSaveable { mutableStateOf(false) }
        if (firstRun && phoneActive && !onTv && !isSignedIn) PhoneSignInCover { onTv = true }
    }

    @Composable
    private fun PhoneSignInCover(onTvInstead: () -> Unit) {
        Dialog(onDismissRequest = onTvInstead, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            Column(
                Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 120.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.setup_phone_signin_heading), style = MaterialTheme.typography.displaySmall, color = Color.White)
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.setup_phone_signin_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(32.dp))
                OutlinedButton(onClick = onTvInstead, modifier = Modifier.focusRequester(focus)) {
                    Text(stringResource(R.string.setup_phone_signin_tv_instead))
                }
            }
        }
    }
}

/** The optional extras on the phone's "You're all set" screen that run on the TV itself. */
internal object PhoneSetupChecks {

    /** What this TV can play, in short lines for a phone screen (Nuvio One's Playback capability check). */
    fun capabilities(context: Context): String {
        val r = com.nuvio.tv.core.player.DeviceCapabilities.detect(context, null)
        val hw = r.videoCodecs.filter { it.supported && it.hardware }.map { it.label }
        return buildList {
            add("Screen: ${r.displaySize}" + r.displayRefreshRate.takeIf { it != "Unknown" }?.let { ", $it" }.orEmpty())
            add("HDR: " + r.hdrTypes.ifEmpty { listOf("none") }.joinToString(", "))
            add("Video: " + r.supportedVideoLabels.joinToString(", ") + if (hw.isNotEmpty()) " (hardware: ${hw.joinToString(", ")})" else "")
            add("Audio: " + r.supportedAudioLabels.joinToString(", "))
            if (r.passthroughLabels.isNotEmpty()) add("Passes to your speakers: " + r.passthroughLabels.joinToString(", "))
            // Display modes need the TV's screen (an activity), which this check runs without.
            if (r.displayModesKnown) add("Frame rate matching: " + if (r.frameRateSwitching) "supported" else "not supported")
            add("")
            add("The full report and suggested settings are on the TV under Settings → Playback → Device Capabilities.")
        }.joinToString("\n")
    }

    /** About 10 seconds. Saved the way Play best saves it, so Play best won't ask again. */
    suspend fun speedTest(context: Context): String {
        val mbps = com.nuvio.tv.core.network.LineSpeedTest.measureDownloadMbps(context)
        if (mbps <= 0.0) return "The test couldn't reach the speed server. Check the TV's internet and try again."
        com.nuvio.tv.core.player.StreamThroughputStore.saveBaseline(mbps)
        return "Your TV downloads at about ${"%.0f".format(mbps)} Mbps. Nuvio uses this to pick streams your connection can play smoothly."
    }
}
