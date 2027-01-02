package com.nuvio.tv.ui.screens.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.nuvioTileLook
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/** The setting that was changed last on a page of Themes & Look, and how much is left of the line round it and of what it switched off: both go together. */
internal class LastChange {
    var key by mutableStateOf<String?>(null)
    val ghost = Animatable(0f)
    internal var seen: Map<String, Any?>? = null
    internal var armed = false

    /** What [setting] switched off is still fading out. */
    @Composable
    fun fading(setting: String): Boolean = remember(this, setting) { derivedStateOf { key == setting && ghost.value > 0f } }.value
}

/** Watches a page's [settings] by name: the preview shows the part the last change is about and draws a line round it ([pointsTo]). [just]: the one changed as the page was drawn anew. [held]: the line stays until the next change. */
@Composable
internal fun rememberLastChange(vararg settings: Pair<String, Any?>, just: String? = null, held: Boolean = false): LastChange {
    val change = remember { LastChange().apply { key = just; armed = just != null } }
    val now = settings.toMap()
    LaunchedEffect(Unit) { // The saved settings arrive just after the page opens: nobody changed those
        delay(SETTLE_MS)
        change.armed = true
    }
    LaunchedEffect(Unit) {
        if (just == null) return@LaunchedEffect
        change.ghost.snapTo(1f)
        change.ghost.animateTo(0f, tween(FADE_MS, GHOST_MS))
    }
    LaunchedEffect(now) {
        val before = change.seen
        change.seen = now
        val moved = now.keys.filter { before != null && now[it] != before[it] }
        if (!change.armed || moved.size != 1) return@LaunchedEffect // Several at once: a reset
        change.ghost.snapTo(1f)
        change.key = moved.first()
        if (held) return@LaunchedEffect
        change.ghost.animateTo(0f, tween(FADE_MS, GHOST_MS))
    }
    return change
}

/** The parts of a [MiniScreen] with a line round them. It draws the lines itself, over its edge where need be, so nothing in it cuts them off. */
internal class PreviewMarks {
    var window: LayoutCoordinates? = null
    val marks = mutableStateListOf<PreviewMark>()
}

internal class PreviewMark {
    /** New each time the part is laid out, so the line is drawn where it is now. */
    var place by mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy())
    var change: LastChange? = null
    var keys: Array<out String> = emptyArray()
    var shape by mutableStateOf<Shape>(RectangleShape)
    var density: Density = Density(1f)
}

internal val LocalPreviewMarks = staticCompositionLocalOf<PreviewMarks?> { null }

/** A line round this part of a preview for a moment after one of the settings [keys] changed. */
@Composable
internal fun Modifier.pointsTo(change: LastChange?, vararg keys: String, shape: Shape = RoundedCornerShape(NuvioTheme.radii.md)): Modifier {
    val marks = LocalPreviewMarks.current ?: return this
    if (change == null) return this
    val mark = remember { PreviewMark() }
    mark.change = change
    mark.keys = keys
    mark.shape = shape
    mark.density = LocalDensity.current
    DisposableEffect(marks, mark) {
        marks.marks += mark
        onDispose { marks.marks -= mark }
    }
    return onGloballyPositioned { mark.place = it }
}

/** Draws the lines of [marks] over the whole window, whose own corners are those of [frame]. */
@Composable
internal fun Modifier.drawsMarks(marks: PreviewMarks, frame: Shape): Modifier {
    val brush = NuvioTheme.focusRing.brush() // theme-check: ok: points at a part of a drawing, not a highlight
    val room = NuvioTheme.spacing.xs
    return onGloballyPositioned { marks.window = it }.drawBehind {
        val window = marks.window?.takeIf { it.isAttached } ?: return@drawBehind
        marks.marks.forEach { mark ->
            val change = mark.change ?: return@forEach
            val strength = change.ghost.value
            if (strength <= 0f || change.key !in mark.keys) return@forEach
            val place = mark.place?.takeIf { it.isAttached } ?: return@forEach
            val seen = window.localBoundingBoxOf(place, clipBounds = false).intersect(size.toRect())
            if (seen.width <= 1f || seen.height <= 1f) return@forEach
            val all = seen.width > size.width - 1f && seen.height > size.height - 1f
            val out = room.toPx() * 0.6f
            val line = seen.inflate(out)
            val outline = (if (all) frame else mark.shape).createOutline(line.size, layoutDirection, if (all) this else mark.density)
            translate(line.left, line.top) { drawOutline(outline, brush, alpha = strength, style = Stroke(out * 0.8f)) }
        }
    }
}

/** Something the setting [key] shows or hides: it is there while [on], and switched off it stays as a fading ghost for a moment, so you see what went. */
@Composable
internal fun Part(change: LastChange, key: String, on: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (on || change.fading(key)) Box(modifier.pointsTo(change, key).graphicsLayer { alpha = if (on) 1f else GHOST * change.ghost.value }, Alignment.CenterStart) { content() }
}

/** A [MiniScreen] close up: on a phone as wide as the page and low, so its texts are as big as the phone's own. */
@Composable
internal fun PreviewWindow(modifier: Modifier, phone: Boolean, tall: Float = PHONE_WINDOW, closer: Float = TV_CLOSE, content: @Composable BoxScope.() -> Unit) =
    MiniScreen(modifier, phone, if (phone) 1f else closer, tall.takeIf { phone }, content)

/** One line of a preview. */
@Composable
internal fun PreviewText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = NuvioTheme.colors.TextPrimary) =
    Text(text, modifier, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** A star and a made-up score. */
@Composable
internal fun PreviewScore(score: String, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(NuvioTheme.spacing.xs), Alignment.CenterVertically) {
    Icon(Icons.Filled.Star, null, Modifier.size(NuvioTheme.spacing.lg), tint = NuvioTheme.colors.Rating)
    PreviewText(score, MaterialTheme.typography.labelLarge)
}

/** Cards side by side that run off the edge of the preview instead of shrinking. */
@Composable
internal fun PreviewRow(modifier: Modifier = Modifier, gap: Dp = NuvioTheme.spacing.md, content: @Composable RowScope.() -> Unit) =
    Row(modifier.wrapContentSize(Alignment.TopStart, unbounded = true), Arrangement.spacedBy(gap), Alignment.CenterVertically, content)

/** The [i]th made-up film's picture, as a card. */
@Composable
internal fun FilmCard(
    i: Int, width: Dp, height: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(NuvioTheme.radii.lg), lit: Boolean = false,
    over: @Composable BoxScope.() -> Unit = {}
) = Box(modifier.size(width, height).nuvioTileLook(lit, shape, NuvioTheme.colors.BackgroundCard)) { // theme-check: ok: a drawing
    val colors = SHOWS[i % SHOWS.size].second
    Scenery(colors[0], colors[1], colors[2], Modifier.fillMaxSize(), flipped = i % 2 == 1)
    over()
}

private const val GHOST = 0.4f
private const val SETTLE_MS = 700L
private const val GHOST_MS = 250
private const val FADE_MS = 350
private const val PHONE_WINDOW = 232f
private const val TV_CLOSE = 1.4f
internal val PREVIEW_ROOM = 20.dp
