// theme-check: off: works out a theme's colours from a picture
package com.nuvio.tv.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.nuvio.tv.core.performance.PerformanceMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * One colour for each page, from the pictures it opens with, for a theme whose shared parts take their colours from it
 * (docs/THEMES.md, "Colours from the page"). It is picked once, when the page has come to rest, and stays until another page
 * opens, however the highlight moves.
 */
object ArtworkAccent {
    /** How long a page's pictures have to stand still before its colour is taken. */
    const val REST_MS = 600L
    /** How long the last page's colour stays on a page that has no pictures yet. */
    private const val WAIT_MS = 5_000L
    /** Hues closer than this look the same: not worth a change. */
    private const val SAME_HUE = 25f
    private const val HUES = 24
    /** Oklab's chroma under which a dot is grey, and the part of a picture that has to have more. */
    private const val GREY = 0.045f
    private const val COLOURED_PART = 0.08f
    private const val SIZE_PX = 48
    /** Looked at in each picture, about. */
    private const val DOTS = 800
    /** Pictures looked at on a page, at most, and pages whose colour is remembered. */
    const val MOST_PICTURES = 9
    private const val MOST_KNOWN = 12

    /** [picked]: its colour is taken, and no other picture changes it. */
    private data class Page(val key: Any, val pictures: List<String>, val picked: Boolean = false)

    private val page = MutableStateFlow<Page?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var app: Context

    /** So that coming back to a page shows its colour at once. Only [color] uses it. */
    private val known = object : LinkedHashMap<List<String>, Color?>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<String>, Color?>) = size > MOST_KNOWN
    }

    /** The page's colour; null: the accent is right. Nothing is looked at while no theme asks for it. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val color: StateFlow<Color?> by lazy {
        flow {
            var shown: Color? = null
            emitAll(combine(page, PerformanceMode.active) { now, light -> now.takeUnless { light } }.transformLatest { now ->
                val next = when {
                    now == null -> { delay(REST_MS); null }
                    now.pictures.isEmpty() -> { delay(WAIT_MS); null }
                    now.pictures in known -> known[now.pictures]
                    else -> {
                        delay(REST_MS)
                        val pixels = now.pictures.mapNotNull { pixelsOf(it) }
                        pick(pixels).also { if (pixels.isNotEmpty()) known[now.pictures] = it }
                    }
                }
                if (next == null || shown?.let { sameHue(it, next) } != true) shown = next
                emit(shown)
                // When none could be loaded, the page's next pictures may.
                if (now != null && now.pictures in known) page.compareAndSet(now, now.copy(picked = true))
            })
        }.stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)
    }

    /** [key] is the page on screen, and [pictures] what there is most of on it; none yet: it keeps the last page's colour for now. */
    fun show(key: Any, pictures: List<String>) = page.update {
        if (it?.key == key && (it.picked || pictures.isEmpty())) it else Page(key, pictures.take(MOST_PICTURES))
    }

    /** The page [key] is gone. Leaves a page opened since alone. */
    fun leave(key: Any) = page.update { if (it?.key == key) null else it }

    /** [own] redrawn in the page's colour, or null while the theme's own are right. */
    @Composable
    internal fun skinFor(own: NuvioSkin, base: ThemeColorPalette, redraw: (ThemeColorPalette) -> NuvioSkin): State<NuvioSkin?> {
        val context = LocalContext.current.let { it.applicationContext ?: it }
        return produceState<NuvioSkin?>(null, own, base) {
            value = null
            if (!own.followsArtwork) return@produceState
            app = context
            color.collectLatest { now ->
                value = now?.let { withContext(Dispatchers.Default) { redraw(base.copy(secondary = it, focusRing = it, focusRingGradient = listOf(it))) } }
            }
        }
    }

    private suspend fun pixelsOf(url: String): IntArray? = try {
        val request = ImageRequest.Builder(app).data(url).size(SIZE_PX).allowHardware(false).build()
        (app.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()?.let { bitmap ->
            IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    internal fun sameHue(a: Color, b: Color): Boolean = abs(a.seenHue() - b.seenHue()).let { minOf(it, 360f - it) } < SAME_HUE

    /** The colour there is most of in these [pictures] together, the strong ones counting for more; null for ones that are nearly all grey. */
    internal fun pick(pictures: List<IntArray>): Color? {
        val weight = FloatArray(HUES)
        val a = FloatArray(HUES)
        val b = FloatArray(HUES)
        var seen = 0
        var coloured = 0
        for (pixels in pictures) for (i in pixels.indices step (pixels.size / DOTS).coerceAtLeast(1)) {
            seen++
            val lab = Color(pixels[i]).convert(ColorSpaces.Oklab)
            val chroma = hypot(lab.green, lab.blue)
            if (chroma < GREY) continue
            coloured++
            val hue = (Math.toDegrees(atan2(lab.blue, lab.green).toDouble()).toFloat() + 360f) % 360f
            val bin = (hue / 360f * HUES).toInt() % HUES
            weight[bin] += chroma
            a[bin] += lab.green
            b[bin] += lab.blue
        }
        if (seen == 0 || coloured < seen * COLOURED_PART) return null
        fun near(values: FloatArray, bin: Int) = values[(bin + HUES - 1) % HUES] + values[bin] + values[(bin + 1) % HUES]
        val best = (0 until HUES).maxBy { near(weight, it) }
        val length = hypot(near(a, best), near(b, best))
        if (length == 0f) return null
        // Only its hue is used: the theme picks how light and how strong.
        return Color(0.65f, near(a, best) / length * 0.12f, near(b, best) / length * 0.12f, 1f, ColorSpaces.Oklab).convert(ColorSpaces.Srgb)
    }
}

/**
 * While this is on screen, it is the page the theme takes its colour from ([ArtworkAccent]), by its [pictures]: what there is
 * most of when it opens. Another [page] is a page of its own, for a screen that shows several.
 */
@Composable
fun FollowArtwork(pictures: List<String>, page: Any? = null) {
    val key = remember(page) { Any() }
    LaunchedEffect(key, pictures) { ArtworkAccent.show(key, pictures) }
    DisposableEffect(key) { onDispose { ArtworkAccent.leave(key) } }
}
