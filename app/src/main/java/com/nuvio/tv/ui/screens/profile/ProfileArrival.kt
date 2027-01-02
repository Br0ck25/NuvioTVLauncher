package com.nuvio.tv.ui.screens.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nuvio.tv.MainUiPrefs
import com.nuvio.tv.ui.components.LaunchMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The way from the profile picker into Home. The picked profile's picture gets a loading ring and the page stays up while
 * Home loads behind it; then the page is zoomed through while the picture flies to its place in Home's top bar, or, where
 * Home shows no picture (a phone), the page fades through to Home.
 */
@Stable
internal class ProfileArrival {
    /** The picked profile; null when nothing is on its way. */
    var pickedId by mutableStateOf<Int?>(null)
        private set
    val active: Boolean get() = pickedId != null

    /** Home has loaded and comes into view. */
    var leaving by mutableStateOf(false)
        private set

    /** The picture flies to Home's top bar as the page leaves. */
    var flies by mutableStateOf(false)
        private set

    private var waited by mutableStateOf(Animatable(0f)) // Milliseconds since the pick
    private var closing by mutableStateOf(Animatable(0f))
    private var left by mutableStateOf(Animatable(0f)) // Milliseconds since the page began to leave

    /** The space everything here is measured in, and the two places the picture goes between. */
    private var page: LayoutCoordinates? = null
    private var home: LayoutCoordinates? = null
    private var picture: LayoutCoordinates? = null
    private var landing: LayoutCoordinates? = null

    fun pick(id: Int) {
        reset()
        waited = Animatable(0f)
        closing = Animatable(0f)
        left = Animatable(0f)
        pickedId = id
    }

    fun reset() {
        pickedId = null
        leaving = false
        flies = false
    }

    /** Runs the ring for as long as Home loads; [ready] tells when that is done. */
    suspend fun load(ready: suspend () -> Unit) {
        coroutineScope {
            val ring = launch { waited.animateTo(WAIT_MS, tween(WAIT_MS.toInt(), easing = LinearEasing)) }
            delay(RING_FORMS_MS)
            ready()
            closing.animateTo(1f, tween(RING_CLOSES_MS, easing = LinearEasing))
            flies = landing?.isAttached == true && home?.isAttached == true && picture?.isAttached == true
            leaving = true
            left.animateTo(LEAVE_MS, tween(LEAVE_MS.toInt(), easing = LinearEasing))
            ring.cancel()
        }
        reset()
    }

    // ---- The picker while it waits
    private val started: Float get() = LaunchMotion.part(waited.value, RING_AT_MS, RING_AT_MS + 267f)

    /** How visible what wasn't picked is. */
    val othersAlpha: Float get() = if (active) lerp(1f, 0.22f, LaunchMotion.easeInOutSoft(started)) else 1f

    /** How visible the hint and the star on the picture are. */
    val hintAlpha: Float get() = if (active) 1f - started else 1f

    /** The picked picture's card gives a little under the press. */
    val press: Float get() = if (active) 1f - 0.067f * sin(PI.toFloat() * LaunchMotion.part(waited.value, 0f, 233f)) else 1f

    /** The light over the logo, passing again and again until Home is ready. */
    val light: Float
        get() {
            val since = waited.value - RING_AT_MS - 100f
            return if (!active || since < 0f || closing.value >= 1f || waited.value >= WAIT_MS) 0f else (since % LIGHT_EVERY_MS / (LIGHT_EVERY_MS * 0.62f)).coerceAtMost(1f) % 1f
        }

    // ---- The way out, in shares of it
    private val length: Float get() = if (flies) FLY_MS else FADE_MS
    private val gone: Float get() = if (leaving) LaunchMotion.part(left.value, 0f, length) else 0f
    private val faded: Float get() = LaunchMotion.part(gone, 0.3f, 1f)

    val pickerAlpha: Float get() = 1f - LaunchMotion.easeInOutSoft(LaunchMotion.part(gone, 0f, if (flies) 0.40f else 0.42f))
    val pickerScale: Float get() = if (flies) 1f + 1.5f * gone.pow(2.2f) else 1f + 0.10f * LaunchMotion.easeInOutSoft(LaunchMotion.part(gone, 0f, 0.45f))

    /** The page is zoomed into at the picture, or into its middle. */
    val pickerOrigin: TransformOrigin
        get() {
            val page = page?.takeIf { it.isAttached } ?: return TransformOrigin.Center
            if (!flies || page.size.width == 0 || page.size.height == 0) return TransformOrigin.Center
            val at = pictureFrom.center
            return TransformOrigin(at.x / page.size.width, at.y / page.size.height)
        }

    /** Home is laid out and loading behind the picker, and must not be seen before this. */
    val homeAlpha: Float
        get() = when {
            !active -> 1f
            flies -> LaunchMotion.easeInOutSoft(LaunchMotion.part(gone, 0.34f, 0.76f))
            else -> LaunchMotion.easeInOutSoft(LaunchMotion.part(faded, 0f, 0.8f))
        }
    val homeScale: Float
        get() = when {
            !active -> 1f
            flies -> lerp(0.88f, 1f, LaunchMotion.easeOut(gone))
            leaving -> lerp(1.05f, 1f, LaunchMotion.easeOut(faded))
            else -> 1f
        }

    /** How far below its place the [order]th part of Home still is, 0 to 1: the title first, then the rows one after the other. */
    fun below(order: Int): Float = if (!leaving || !flies || order > 3) 0f else
        1f - LaunchMotion.easeOut(LaunchMotion.part(left.value, 233f + order * 83f, 733f + order * 83f))

    /** Home's own picture shows once the flying one has landed on it. */
    val landed: Boolean get() = !active || (leaving && (!flies || gone >= 1f))

    // ---- The picture on its way
    private var pictureFrom = Rect.Zero

    /** Where the picked picture is now, in the page. */
    private fun flight(): Rect {
        if (!leaving) pictureFrom = bounds(page, picture) ?: pictureFrom
        val from = pictureFrom
        val to = bounds(home, landing)
        if (!flies || to == null) return from
        val e = LaunchMotion.easeInOut(gone)
        val centre = Offset(
            lerp(from.center.x, to.center.x, e),
            lerp(from.center.y, to.center.y, LaunchMotion.easeOut(gone) * 0.55f + e * 0.45f)
        )
        return Rect(centre, lerp(from.width, to.width, e) / 2f)
    }

    private fun bounds(space: LayoutCoordinates?, of: LayoutCoordinates?): Rect? =
        if (space?.isAttached == true && of?.isAttached == true) space.localBoundingBoxOf(of, clipBounds = false) else null

    val pictureAt: Rect get() = flight()
    val flying: Boolean get() = leaving && flies && gone < 1f

    fun onPage(at: LayoutCoordinates) { page = at }
    fun onHome(at: LayoutCoordinates) { home = at }
    fun onPicture(at: LayoutCoordinates) { picture = at }
    fun onLanding(at: LayoutCoordinates?) { landing = at }

    /** The loading ring: one arc going round, which closes when Home is ready and opens out as the page leaves. */
    fun DrawScope.ring(at: Rect) {
        val away = LaunchMotion.part(left.value, 67f, 367f).takeIf { leaving && flies } ?: 0f
        val alpha = if (flies) 1f - away else pickerAlpha
        if (alpha <= 0f) return
        val unit = at.width / 192f * lerp(1f, 1.25f, LaunchMotion.easeOut(away))
        val radius = 115f * unit
        val topLeft = at.center - Offset(radius, radius)
        val box = Size(radius * 2f, radius * 2f)
        drawCircle(Color.White, radius, at.center, alpha = 0.12f * alpha, style = Stroke(5f * unit)) // theme-check: ok: the launch animation's ring
        val open = LaunchMotion.easeInOutSoft(started)
        val sweep = lerp(lerp(1f, 0.28f, open) + 0.06f * sin(waited.value * 0.06f / 13f) * started, 1f, LaunchMotion.easeInOutSoft(LaunchMotion.part(closing.value, 0f, 0.91f))).coerceIn(0f, 1f)
        val brush = Brush.linearGradient(RING, start = topLeft, end = topLeft + Offset(box.width, box.height))
        rotate((waited.value - RING_AT_MS) * 0.276f, at.center) {
            fun arc(width: Float, seen: Float) =
                drawArc(brush, 0f, 360f * sweep, false, topLeft, box, alpha = seen * alpha, style = Stroke(width * unit, cap = StrokeCap.Round))
            for (glow in GLOW) arc(glow, 0.1f)
            arc(6f, 1f)
        }
    }

    private companion object {
        const val WAIT_MS = 600_000f
        const val RING_AT_MS = 167f
        const val RING_FORMS_MS = 433L
        const val RING_CLOSES_MS = 366
        const val LIGHT_EVERY_MS = 1300f
        const val FLY_MS = 767f
        const val FADE_MS = 667f
        const val LEAVE_MS = 983f // The last row is in place
        val RING = listOf(Color(0xFF55F0F7), Color(0xFF7C6CF5), Color(0xFFD966EC)) // theme-check: ok: the launch animation's ring
        val GLOW = floatArrayOf(30f, 25f, 20f, 15f, 10f)
    }
}

/** Set by `MainActivity` around the profile picker and Home; null on every other page that shows their parts. */
internal val LocalProfileArrival = staticCompositionLocalOf<ProfileArrival?> { null }

/** Home, or whatever a picked profile opens on: behind the picker while it loads, then coming into view. */
internal fun Modifier.arrivesFromPicker(arrival: ProfileArrival): Modifier = if (!arrival.active) this else
    graphicsLayer {
        // Not quite nothing: its pictures are ready on the graphics chip by the time it shows. The picker is in front.
        alpha = arrival.homeAlpha.coerceAtLeast(0.004f)
        scaleX = arrival.homeScale
        scaleY = scaleX
        transformOrigin = TransformOrigin(0.5f, 0.46f)
    }.onPlaced(arrival::onHome)

/** The profile's picture in Home's top bar: where the picked picture lands. */
@Composable
internal fun Modifier.profileLandsHere(): Modifier {
    val arrival = LocalProfileArrival.current ?: return this
    return onPlaced(arrival::onLanding).graphicsLayer { alpha = if (arrival.landed) 1f else 0f }
}

/** The [order]th part of Home from the top, which rises into its place as the page comes into view. */
@Composable
internal fun Modifier.risesIntoHome(order: Int): Modifier {
    val arrival = LocalProfileArrival.current ?: return this
    return layout { measurable, constraints ->
        val part = measurable.measure(constraints)
        layout(part.width, part.height) { part.place(0, (arrival.below(order) * 25.dp.toPx()).roundToInt()) }
    }
}

/**
 * Around the profile picker: its background and its content leave separately, and the picked picture goes its own way
 * in front of both. [ready] says Home has loaded. The page keeps its look while the picked profile's [prefs] come in.
 */
@Composable
internal fun ProfileArrivalStage(arrival: ProfileArrival, ready: Boolean, prefs: MainUiPrefs, content: @Composable () -> Unit) {
    val picker = remember { arrayOf(prefs) }
    if (!arrival.active) picker[0] = prefs
    val isReady = rememberUpdatedState(ready)
    LaunchedEffect(arrival.pickedId) {
        if (arrival.active) arrival.load { snapshotFlow { isReady.value }.first { it } }
    }
    Box(
        Modifier.fillMaxSize().onPlaced(arrival::onPage)
            // Nothing behind it may be touched while it loads.
            .then(if (arrival.active && !arrival.leaving) Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } } else Modifier)
    ) {
        val look = picker[0]
        NuvioTheme(
            look.theme, look.font, look.amoledMode, look.amoledSurfacesMode, look.settingsUiStyle, look.customThemeColors,
            look.skins.launcher, look.skins.own, content
        )
    }
}

/** The picker's background, which Home fades in over. */
@Composable
internal fun Modifier.staysBehindHome(): Modifier {
    val arrival = LocalProfileArrival.current ?: return this
    return graphicsLayer { alpha = if (arrival.active) 1f - arrival.homeAlpha else 1f }
}

/** The picker's content, which is zoomed through. */
@Composable
internal fun Modifier.leavesForHome(): Modifier {
    val arrival = LocalProfileArrival.current ?: return this
    return graphicsLayer {
        if (!arrival.active) return@graphicsLayer
        alpha = arrival.pickerAlpha
        scaleX = arrival.pickerScale
        scaleY = scaleX
        transformOrigin = arrival.pickerOrigin
    }
}

/** The picked picture with its ring, in front of the picker. */
@Composable
internal fun PickedPicture(picture: @Composable (Modifier) -> Unit) {
    val arrival = LocalProfileArrival.current?.takeIf { it.active } ?: return
    Box(Modifier.fillMaxSize().graphicsLayer {
        if (arrival.flies) return@graphicsLayer
        scaleX = arrival.pickerScale
        scaleY = scaleX
    }) {
        picture(
            Modifier.graphicsLayer {
                val at = arrival.pictureAt
                alpha = if (arrival.flying) 1f else 0f
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = at.width / size.width.coerceAtLeast(1f)
                scaleY = scaleX
                translationX = at.left
                translationY = at.top
            }
        )
        Canvas(Modifier.fillMaxSize()) { with(arrival) { ring(pictureAt) } }
    }
}
