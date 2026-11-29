package com.nuvio.tv.ui.screens.profile

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * Launcher: after [IDLE_LIMIT_MS] with no remote or touch input, the app returns to the profile picker.
 * Fork file; MainActivity calls [touch] on every input and shows [ProfileIdleReturn] next to its
 * existing "switch profile" action.
 *
 * It never fires while something is playing (video, Live TV or music: [AudioManager.isMusicActive]), so
 * a movie watched without touching the remote is left alone, and the clock only runs while the app is
 * on screen, so coming back from another app or an external player starts a fresh 15 minutes.
 */
object ProfileIdle {
    const val IDLE_LIMIT_MS = 15 * 60 * 1000L
    private const val CHECK_EVERY_MS = 20_000L

    @Volatile
    private var lastInputAt = SystemClock.elapsedRealtime()

    fun touch() {
        lastInputAt = SystemClock.elapsedRealtime()
    }

    internal fun idleFor(): Long = SystemClock.elapsedRealtime() - lastInputAt

    internal fun checkEveryMs() = CHECK_EVERY_MS
}

/** [enabled] is true when there is a picker to go back to (several profiles, or a PIN). */
@Composable
fun ProfileIdleReturn(enabled: Boolean, onIdle: () -> Unit) {
    if (!enabled) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val onIdleNow by rememberUpdatedState(onIdle)
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            ProfileIdle.touch()
            while (true) {
                delay(ProfileIdle.checkEveryMs())
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (audio?.isMusicActive == true) {
                    ProfileIdle.touch()
                } else if (ProfileIdle.idleFor() >= ProfileIdle.IDLE_LIMIT_MS) {
                    ProfileIdle.touch()
                    onIdleNow()
                }
            }
        }
    }
}
