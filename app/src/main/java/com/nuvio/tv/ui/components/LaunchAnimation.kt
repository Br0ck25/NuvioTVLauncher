package com.nuvio.tv.ui.components

import android.graphics.PixelFormat
import android.os.Build
import android.view.SurfaceView
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentBrush
import kotlin.math.roundToInt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal val IconSize = 288.dp
internal val OpeningSize = 300.dp // The animation at this size starts exactly on the icon
private val WordmarkSize = 480.dp
private const val WORDMARK_MAX_WIDTH = 1.165f // Of the screen, for phones: the logo itself fills three quarters of it
private val SpinnerOffset = 96.dp
// The system's start-up icon is smaller than the logo the animation starts on: it grows into it in the first 9 of 129 frames.
private const val WORDMARK_REVEAL = 9f / 129f

@Composable
private fun wordmarkSize(): Dp = minOf(WordmarkSize, (LocalConfiguration.current.screenWidthDp * WORDMARK_MAX_WIDTH).dp)

internal class LaunchAnimationState(
    @param:RawRes val resource: Int,
    @param:DrawableRes val icon: Int,
    /** The app icon colour the animation is drawn in. */
    val option: com.nuvio.tv.domain.model.AppIconOption = com.nuvio.tv.domain.model.AppIconOption.ORIGINAL,
    /** The word ULTRA in the icon colours instead of white. */
    val colouredLauncher: Boolean = false
) {
    val windowEntered = CompletableDeferred<Unit>()
    var playing by mutableStateOf(true)

    /** When the glow behind the logo began to come up, in frame time; 0 before. */
    var glowNanos by mutableLongStateOf(0L)
}

/** The splash colour with the launch glow coming up over it, before the animation draws its own. */
@Composable
private fun Modifier.launchGlow(state: LaunchAnimationState): Modifier {
    val context = LocalContext.current
    val backdrop = remember(context) { LaunchBackdrop(context) }
    val now = remember(state) { mutableLongStateOf(0L) }
    LaunchedEffect(state) {
        do withFrameNanos { now.longValue = it } while (LaunchMotion.backdropAlpha(state.glowMs(now.longValue)) < 1f)
    }
    return drawBehind {
        drawIntoCanvas { backdrop.draw(it.nativeCanvas, size.width.toInt(), size.height.toInt(), LaunchMotion.backdropAlpha(state.glowMs(now.longValue))) }
    }
}

private fun LaunchAnimationState.glowMs(now: Long): Float = if (glowNanos == 0L) 0f else (now - glowNanos) / 1_000_000f

/**
 * The launch splash. Once its surface shows the first frame, [LaunchAnimationPlayer] draws everything,
 * including the loading spinner and the fade-out when [fadingOut] turns true. The Compose icon and
 * spinner below are only visible before that, or if the animation fails to load.
 */
@Composable
internal fun LaunchAnimation(state: LaunchAnimationState, fadingOut: Boolean, modifier: Modifier = Modifier) {
    val appContext = LocalContext.current.applicationContext
    val surfaceSupported by produceState<Boolean?>(null) {
        value = withContext(Dispatchers.Default) { LaunchAnimationGpu.surfaceSupported(appContext) }
    }
    when (surfaceSupported) {
        true -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            SurfaceLaunchAnimation(state, fadingOut, modifier)
        } else {
            WindowLaunchAnimation(state, fadingOut, modifier)
        }
        false -> WindowLaunchAnimation(state, fadingOut, modifier)
        null -> Box(
            modifier = modifier.fillMaxSize().launchGlow(state),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(state.icon),
                contentDescription = stringResource(R.string.cd_nuvio_logo),
                modifier = Modifier.size(IconSize)
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun SurfaceLaunchAnimation(state: LaunchAnimationState, fadingOut: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val spinnerSize = NuvioTheme.spacing.xxxl
    val spinnerBrush = NuvioTheme.palette.accentBrush()
    var surfaceShowing by remember { mutableStateOf(false) }
    var surfaceFailed by remember { mutableStateOf(false) }
    val wordmark = wordmarkSize()
    val player = remember(state) {
        val spinnerPx = with(density) { spinnerSize.toPx() }
        LaunchAnimationPlayer(
            context = context,
            resource = state.resource,
            option = state.option,
            colouredLauncher = state.colouredLauncher,
            sizePx = with(density) { wordmark.roundToPx() },
            openingScale = OpeningSize / wordmark,
            revealFraction = WORDMARK_REVEAL,
            spinner = LaunchAnimationPlayer.Spinner(spinnerPx, with(density) { SpinnerOffset.toPx() }),
            onFirstFrame = { surfaceShowing = true }
        )
    }
    DisposableEffect(player) {
        LaunchAnimationGpu.markSurfaceStarted(context.applicationContext)
        onDispose {
            player.release()
            LaunchAnimationGpu.markSurfaceFinished(context.applicationContext)
        }
    }
    LaunchedEffect(player, spinnerBrush) {
        player.setSpinnerBrush(spinnerBrush, with(density) { spinnerSize.toPx() })
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(state, lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        val opening = launch {
            withFrameNanos { state.glowNanos = it }
            delay(LaunchMotion.HOLD_MS)
        }
        withTimeoutOrNull(500) { state.windowEntered.await() }
        val duration = player.prepared.await()
        opening.join()
        if (duration != null) {
            val finished = CompletableDeferred<Unit>()
            player.play(duration, state.glowNanos) { finished.complete(Unit) }
            finished.await()
        } else {
            surfaceFailed = true
        }
        state.playing = false
    }
    LaunchedEffect(fadingOut) {
        if (fadingOut) player.fadeOut()
    }

    // Compose must stay transparent under a visible surface, or the overlay's own fade would
    // darken Home twice while the surface fades out.
    val composeSplash = !surfaceShowing || surfaceFailed
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (composeSplash) Modifier.launchGlow(state) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (composeSplash) {
            Image(
                painter = painterResource(state.icon),
                contentDescription = stringResource(R.string.cd_nuvio_logo),
                modifier = Modifier.size(IconSize)
            )
        }
        if (!surfaceFailed) {
            AndroidView(
                factory = { viewContext ->
                    SurfaceView(viewContext).apply {
                        setZOrderOnTop(true)
                        holder.setFormat(PixelFormat.TRANSLUCENT)
                        holder.addCallback(player)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        AnimatedVisibility(
            visible = surfaceFailed && !state.playing,
            modifier = Modifier.offset(y = SpinnerOffset),
            enter = fadeIn(tween(delayMillis = 400))
        ) {
            LoadingIndicator(modifier = Modifier.size(spinnerSize))
        }
    }
}

@Composable
private fun WindowLaunchAnimation(state: LaunchAnimationState, fadingOut: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val wordmark = wordmarkSize()
    val sizePx = with(density) { wordmark.roundToPx() }
    val loaded = remember(state) { CompletableDeferred<LottieComposition?>() }
    var composition by remember(state) { mutableStateOf<LottieComposition?>(null) }
    LaunchedEffect(state) {
        val result = withContext(Dispatchers.IO) {
            runCatching { LottieCompositionFactory.fromRawResSync(context.applicationContext, state.resource, null).value }
                .getOrNull()
        }
        composition = result
        loaded.complete(result)
    }
    val drawable = remember(composition, sizePx) {
        composition?.let { loadedComposition ->
            LottieDrawable().apply {
                setComposition(loadedComposition)
                com.nuvio.tv.launcher.AppIconSplash.apply(context, this, state.option, state.colouredLauncher)
                setBounds(0, 0, sizePx, sizePx)
            }
        }
    }
    val progress = remember(state) { Animatable(0f) }
    val started by remember(state) { derivedStateOf { progress.value > 0f } }
    val tag by produceState<VersionTag?>(null) { value = withContext(Dispatchers.IO) { VersionTag(context.applicationContext, VersionTag.Place.Launch) } }
    val exit by animateFloatAsState(
        targetValue = if (fadingOut) 1f else 0f,
        animationSpec = tween(LaunchMotion.EXIT_MS, easing = LinearEasing),
        label = "launchExit" // theme-check: ok: animation debug label
    )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(state, lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        val opening = launch {
            withFrameNanos { state.glowNanos = it }
            delay(LaunchMotion.HOLD_MS)
        }
        withTimeoutOrNull(500) { state.windowEntered.await() }
        val loadedComposition = loaded.await()
        opening.join()
        if (loadedComposition != null) {
            // The logo may leave before the light has quite passed over it: that goes on meanwhile.
            val leave = launch { snapshotFlow { progress.value }.first { it >= LaunchMotion.EXIT_FRAME / LaunchMotion.FRAMES }; state.playing = false }
            progress.animateTo(1f, tween(loadedComposition.duration.roundToInt(), easing = LinearEasing))
            leave.join()
        }
        state.playing = false
    }

    Box(
        modifier = modifier.fillMaxSize().launchGlow(state),
        contentAlignment = Alignment.Center
    ) {
        val lottie = drawable
        if (lottie == null || !started) {
            Image(
                painter = painterResource(state.icon),
                contentDescription = stringResource(R.string.cd_nuvio_logo),
                modifier = Modifier.size(IconSize)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = LaunchMotion.exitLogoAlpha(exit) } // The whole screen's: the logo's own would cut it off as it grows
                    .wrapContentSize()
                    .requiredSize(wordmark) // Wider than a phone; the logo in it isn't
                    .graphicsLayer {
                        val reveal = (progress.value / WORDMARK_REVEAL).coerceIn(0f, 1f)
                        val scale = lerp(OpeningSize / wordmark, 1f, EaseInOut.transform(reveal)) * LaunchMotion.exitScale(exit)
                        scaleX = scale
                        scaleY = scale
                    }
                    .drawBehind {
                        drawIntoCanvas { canvas ->
                            lottie.progress = progress.value
                            lottie.draw(canvas.nativeCanvas)
                            tag?.draw(canvas.nativeCanvas, size.width, progress.value * LaunchMotion.FRAMES)
                        }
                    }
            )
        }
        AnimatedVisibility(
            visible = !state.playing && !fadingOut,
            modifier = Modifier.offset(y = SpinnerOffset),
            enter = fadeIn(tween(delayMillis = 400))
        ) {
            LoadingIndicator(modifier = Modifier.size(NuvioTheme.spacing.xxxl))
        }
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun LaunchAnimationPlayer.setSpinnerBrush(brush: Brush, sizePx: Float) = when (brush) {
    is ShaderBrush -> setSpinnerPaint(brush.createShader(Size(sizePx, sizePx)), 0)
    is SolidColor -> setSpinnerPaint(null, brush.value.toArgb())
    else -> setSpinnerPaint(null, Color.White.toArgb()) // theme-check: ok: fallback paint for an unknown brush type
}
