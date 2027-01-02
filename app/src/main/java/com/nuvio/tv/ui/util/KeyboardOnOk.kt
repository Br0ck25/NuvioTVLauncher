package com.nuvio.tv.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest

/** Whether the keyboard of a text box in [KeyboardOnOk] is open. */
@Stable
class BoxKeyboard {
    var open by mutableStateOf(false)
}

/** Round a text box with a button beside it: a remote can pass over the box, and the keyboard opens on OK. The box takes [keyboardOnOk]. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun KeyboardOnOk(state: BoxKeyboard, content: @Composable () -> Unit) {
    val system = LocalSoftwareKeyboardController.current
    // Everything that asks for the keyboard (OK, a tap, a screen reader's click) asks here.
    val keyboard = remember(state, system) {
        object : SoftwareKeyboardController {
            override fun show() {
                state.open = true
                system?.show() // Already open for us, but put away by its own button
            }

            override fun hide() {
                state.open = false
                system?.hide()
            }
        }
    }
    // The box asks for the keyboard as soon as it has the highlight; that waits here until it is wanted.
    val wait = remember(state) {
        PlatformTextInputInterceptor { request, next ->
            snapshotFlow { state.open }.collectLatest { if (it) next.startInputMethod(request) }
            awaitCancellation()
        }
    }
    CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
        InterceptPlatformTextInput(wait, content)
    }
}

/** For the text box in [KeyboardOnOk]: Back closes the keyboard and leaves the highlight on the box. A finger opens the keyboard at once. */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.keyboardOnOk(state: BoxKeyboard): Modifier = composed {
    val input = LocalInputModeManager.current
    val handheld = rememberIsPhoneDevice() // A TV box can start out in touch mode too
    fun byFinger() = handheld && input.inputMode == InputMode.Touch
    // Left to the system, a TV keyboard that passes Back on to us (Fire TV) also moved the highlight off the box.
    fun backCloses(event: KeyEvent): Boolean {
        if (event.key != Key.Back || !state.open || byFinger()) return false
        if (event.type == KeyEventType.KeyUp) state.open = false
        return true
    }
    onFocusChanged { state.open = it.isFocused && byFinger() }
        .onPreInterceptKeyBeforeSoftKeyboard(::backCloses) // From a remote, before the keyboard has it
        .onPreviewKeyEvent(::backCloses) // From a phone, or passed on by the keyboard
}
