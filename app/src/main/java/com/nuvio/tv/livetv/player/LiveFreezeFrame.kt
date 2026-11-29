package com.nuvio.tv.livetv.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.livetv.ondemand.OnDemandEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Launcher: "Freeze the picture when changing channels". While on, the Live TV picture keeps the last frame
 * on screen as the next channel starts, instead of going black, so zapping feels quicker (the player view's
 * "keep content on player reset"). Fork file; `LivePlayerSurface` reads this and applies it to its view.
 */
@Composable
fun rememberFreezeFrameOnSwitch(): State<Boolean> {
    val context = LocalContext.current
    return produceState(initialValue = false, context) {
        val prefs = runCatching {
            EntryPointAccessors.fromApplication(context.applicationContext, OnDemandEntryPoint::class.java).liveTvPreferences()
        }.getOrNull() ?: return@produceState
        prefs.settings.map { it.freezeFrameOnSwitch }.distinctUntilChanged().collect { value = it }
    }
}
