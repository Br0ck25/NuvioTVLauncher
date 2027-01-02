package com.nuvio.tv.core.launcher

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.profile.ProfileIdleStore
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/**
 * Coming back from another app goes straight to Home, as in any launcher. Android often closes the app behind a video
 * app to free memory, so coming back can be a whole new start: this remembers, until the TV restarts, that the app was
 * already in use and whether a profile was picked. Only a real start gets the start-up animation and the profile picker.
 */
internal object ReturnToHome {
    private const val PREFS = "return_to_home"
    private const val KEY_BOOT = "boot"
    private const val KEY_PICKED = "picked"
    private const val KEY_BACKGROUND = "background"

    /** A start that is really a return: [picked] carries on with the profile in use, [background] is Home's colour. */
    data class Returning(val picked: Boolean, val background: Color)

    private fun prefsOf(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) // sync-check: ok: what this TV was doing since it was switched on

    /** How often the TV has been started, or null where Android doesn't say (then every start counts as a real one). */
    private fun bootCount(context: Context): Int? =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT) }.getOrNull()

    /**
     * Null on a real start, and on phones, where the app is opened and closed like any other. [restored]: Android is
     * putting back the same screen itself. "Return to Profile Picker on Standby" still asks, as the standby may have
     * passed while the app was closed.
     */
    fun read(context: Context, restored: Boolean): Returning? {
        if (MobileMode.isPhoneDevice(context)) return null
        val prefs = prefsOf(context)
        val sameRun = bootCount(context)?.let { it == prefs.getInt(KEY_BOOT, -1) } == true
        if (!sameRun && !restored) return null
        return Returning(
            picked = sameRun && prefs.getBoolean(KEY_PICKED, false) && !ProfileIdleStore.onStandby(context),
            background = Color(prefs.getInt(KEY_BACKGROUND, Color.Black.toArgb())) // theme-check: ok: the saved theme colour
        )
    }

    fun save(context: Context, picked: Boolean, background: Color) {
        prefsOf(context).edit().putInt(KEY_BOOT, bootCount(context) ?: -1).putBoolean(KEY_PICKED, picked)
            .putInt(KEY_BACKGROUND, background.toArgb()).apply()
    }

    /** Before the app restarts itself on purpose: that is a real start. Written at once, the process is about to end. */
    fun forget(context: Context) {
        prefsOf(context).edit().clear().commit()
    }
}

/** Keeps [ReturnToHome] up to date. [picked]: a profile is in use that doesn't ask for a PIN. */
@Composable
internal fun KeepReturnToHome(picked: Boolean) {
    val context = LocalContext.current
    val background = NuvioTheme.colors.Background
    LaunchedEffect(picked, background) { ReturnToHome.save(context, picked, background) }
}

/** Home's empty background while it loads again after another app; the spinner joins only when that takes a moment. */
@Composable
internal fun ReturningScreen(background: Color, modifier: Modifier = Modifier) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SPINNER_AFTER_MS)
        slow = true
    }
    val spinner by animateFloatAsState(
        targetValue = if (slow) 1f else 0f,
        animationSpec = tween(300),
        label = "returningSpinner" // theme-check: ok: animation debug label
    )
    Box(modifier.fillMaxSize().background(background), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(NuvioTheme.spacing.xxxl).graphicsLayer { alpha = spinner })
    }
}

private const val SPINNER_AFTER_MS = 900L
