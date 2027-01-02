package com.nuvio.tv.launcher

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.ambient.AmbientWatchingWindow
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Screen Off (Music, nuTube and Quick Settings): the picture goes black and whatever plays goes on. */
internal object ScreenOff {
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on

    fun start() { _on.value = true }
    fun end() { _on.value = false }
}

/** The black over everything while [ScreenOff] is on, in a window of its own: Now Playing has one too. Any button but the volume ends it. */
@Composable
internal fun ScreenOffCover() {
    val on by ScreenOff.on.collectAsState()
    if (!on) return
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { ScreenOff.end() }
    Dialog(
        onDismissRequest = ScreenOff::end,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false)
    ) {
        AmbientWatchingWindow(watching = true) // No screensaver under it
        // A video keeps the TV awake by itself. Music doesn't, and a sleeping TV stops it.
        val view = LocalView.current
        val music = rememberMusicActive()
        DisposableEffect(view, music) {
            view.keepScreenOn = music
            onDispose { view.keepScreenOn = false }
        }
        val focus = remember { FocusRequester() }
        var hint by remember { mutableStateOf(true) }
        var pressed by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            focus.requestFocusAfterFrames()
            delay(HINT_MS)
            hint = false
        }
        Box(
            Modifier.fillMaxSize().background(Color.Black) // theme-check: ok: the screen is off
                .pointerInput(Unit) { detectTapGestures { ScreenOff.end() } }
                .onPreviewKeyEvent { event ->
                    val key = event.nativeKeyEvent
                    if (key.keyCode in VOLUME) return@onPreviewKeyEvent false
                    // On release, so the page underneath never gets half of the press.
                    if (key.action == KeyEvent.ACTION_DOWN) pressed = true else if (pressed) ScreenOff.end()
                    true
                }
                .focusRequester(focus).focusable(), // theme-check: ok: only takes the remote
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(hint, enter = fadeIn(), exit = fadeOut()) {
                Text(stringResource(R.string.screen_off_hint), style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextSecondary)
            }
        }
    }
}

private const val HINT_MS = 3_000L
private val VOLUME = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE)
