package com.nuvio.tv

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.launcher.ReturnToHome
import com.nuvio.tv.core.launcher.ReturningScreen
import com.nuvio.tv.ui.components.LaunchAnimation
import com.nuvio.tv.ui.components.LaunchAnimationState
import com.nuvio.tv.ui.components.LaunchMotion
import com.nuvio.tv.ui.components.StartupDestination
import com.nuvio.tv.ui.components.StartupSplashScreen

/**
 * The start-up splash over the app: the launch animation on a cold start, otherwise the profile's splash screen. Fades
 * out once [showSplash] turns false. After the profile picker the picker itself stays up instead (`ProfileArrival`).
 */
@Composable
internal fun StartupSplashOverlay(
    /** The app isn't ready yet. */
    showSplash: Boolean,
    startupDestination: StartupDestination,
    splashBackground: SplashBackground,
    intro: LaunchAnimationState? = null,
    /** Back from another app: only Home's background, no logo. */
    returning: ReturnToHome.Returning? = null,
    /** Whether the splash hides the app, so the remote's keys must not reach it. */
    onCovering: (Boolean) -> Unit = {},
    onSplashHidden: () -> Unit
) {
    androidx.compose.runtime.SideEffect { onCovering(showSplash) }
    val animatedSplashAlpha = animateFloatAsState(
        targetValue = if (showSplash) 1f else 0f,
        animationSpec = tween(if (showSplash) 200 else LaunchMotion.EXIT_MS.toInt(), easing = LinearEasing),
        label = "startupSplashAlpha" // theme-check: ok: animation debug label
    )
    val splashVisible by remember(showSplash) {
        derivedStateOf { showSplash || animatedSplashAlpha.value > 0f }
    }
    LaunchedEffect(splashVisible, showSplash, startupDestination) {
        if (!splashVisible && !showSplash && startupDestination != StartupDestination.ProfileSelection) onSplashHidden()
    }
    if (splashVisible) {
        val initialLaunch = remember { intro?.playing == true }
        if (initialLaunch && intro != null) {
            // The intro stays on its last frame (with the loading spinner) until the app is ready, then leaves
            // straight into it: no second splash after it.
            LaunchAnimation(intro, fadingOut = !showSplash, modifier = Modifier.graphicsLayer { alpha = LaunchMotion.exitAlpha(1f - animatedSplashAlpha.value) })
            return
        }
        if (returning != null) {
            ReturningScreen(returning.background, Modifier.graphicsLayer { alpha = animatedSplashAlpha.value })
            return
        }
        StartupSplashScreen(
            profileColorHex = splashBackground.profileColorHex,
            profileBackgroundUrl = splashBackground.backgroundUrl,
            backgroundCacheKey = splashBackground.backgroundCacheKey,
            skipGradient = splashBackground.skipGradient,
            modifier = Modifier.graphicsLayer { alpha = animatedSplashAlpha.value }
        )
    }
}

/**
 * The very first frame, before the app itself is composed: only bundled assets. On a cold open it matches the launch
 * animation's first look (its icon on the splash colour), so the animation starts without a different screen between.
 */
@Composable
internal fun StartupFirstFrame(intro: LaunchAnimationState?, returning: ReturnToHome.Returning?) {
    when {
        returning != null -> ReturningScreen(returning.background)
        intro != null -> Box(
            modifier = Modifier.fillMaxSize().background(colorResource(R.color.splash_background)),
            contentAlignment = Alignment.Center
        ) {
            Image(painter = painterResource(intro.icon), contentDescription = null, modifier = Modifier.size(288.dp))
        }
        else -> StartupSplashScreen(profileColorHex = null, profileBackgroundUrl = null, skipGradient = true)
    }
}
