package com.nuvio.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.performance.PerformanceMode
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.theme.NuvioTheme
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/** The page that scrolls under glass bars ([SkinPanelKind.BAR]), which blur it as it moves. */
internal class PageBehind(val haze: HazeState = HazeState()) {
    /** How many bars blur it now: with none, the page is drawn as if there was no glass. */
    var bars by mutableIntStateOf(0)
}

/** The page behind the bars drawn here; null where nothing can be blurred as it moves. */
internal val LocalPageBehind = compositionLocalOf<PageBehind?> { null }

/** Marks the page that [behind]'s bars blur. Not for what holds the bars themselves. */
internal fun Modifier.pageBehind(behind: PageBehind): Modifier = if (behind.bars > 0) hazeSource(behind.haze) else this

/** [fill] over the moving page, blurred; null before Android 12, in Performance Mode, or with no [LocalPageBehind]. */
@Composable
internal fun Modifier.liveGlass(fill: Brush): Modifier? {
    val behind = LocalPageBehind.current ?: return null
    if (!MobileMode.blursLive || PerformanceMode.active.value) return null
    DisposableEffect(behind) {
        behind.bars++
        onDispose { behind.bars-- }
    }
    val page = NuvioTheme.colors.Background
    return hazeEffect(behind.haze) {
        blurRadius = BLUR
        noiseFactor = 0f
        inputScale = HazeInputScale.Fixed(0.33f) // So wide a blur needs little detail, and it is drawn on every frame of a scroll
        backgroundColor = page
        tints = listOf(HazeTint(DIM, BlendMode.Modulate)) // Text on it stays readable over a white poster
    }.paintedOnce(fill, null)
}

private val BLUR = 24.dp

/** What is left of the page's light, its colours kept. */
private val DIM = Color(0xFFD0D0D0) // theme-check: ok: how much the glass dims, not a theme colour
