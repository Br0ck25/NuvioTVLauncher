package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioButtonLook
import com.nuvio.tv.ui.components.NuvioSwitch
import com.nuvio.tv.ui.components.SkinPanelKind
import com.nuvio.tv.ui.components.nuvioRowLook
import com.nuvio.tv.ui.components.skinNavContent
import com.nuvio.tv.ui.components.skinNavFill
import com.nuvio.tv.ui.components.skinPanel
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColors

/** The parts a theme changes, close up: the menu, and a panel with its buttons, rows and switches. */
@Composable
internal fun ThemeCloseUp(modifier: Modifier = Modifier) = MiniScreen(modifier, phone = false, closer = TV_CLOSER) {
    Scenery(ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber, Modifier.fillMaxSize().fadeDown(), sunAt = SUN_AT)
    val film = DpSize(TV_WIDTH.dp / TV_CLOSER, TV_HEIGHT.dp / TV_CLOSER)
    val edge = NuvioTheme.spacing.md
    Row(Modifier.fillMaxSize().padding(edge), horizontalArrangement = Arrangement.spacedBy(edge), verticalAlignment = Alignment.CenterVertically) {
        IconRail(Modifier.width(RAIL_WIDTH).fillMaxHeight(), DpOffset(edge, edge), film)
        Choices(Modifier.weight(1f).fillMaxHeight(), DpOffset(RAIL_WIDTH + edge * 2, edge), film, tight = true)
    }
}

/** The theme picked, on a phone: a wide window that is read at its own size. */
@Composable
internal fun ThemeWindow(modifier: Modifier) = MiniScreen(modifier, phone = true, tall = WINDOW_TALL) {
    val film = DpSize(PHONE_WIDTH.dp, WINDOW_TALL.dp)
    Scenery(ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber, Modifier.fillMaxSize(), sunAt = SUN_AT)
    Choices(Modifier.padding(NuvioTheme.spacing.lg).fillMaxWidth(), DpOffset(NuvioTheme.spacing.lg, NuvioTheme.spacing.lg), film)
}

/** A theme small enough to stand beside the others: one panel over a picture, with a highlighted row and one at rest. */
@Composable
internal fun ThemeThumb(modifier: Modifier) = MiniScreen(modifier, phone = true, closer = THUMB_CLOSER, tall = THUMB_TALL) {
    Scenery(ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber, Modifier.fillMaxSize(), sunAt = SUN_AT)
    Column(
        Modifier.padding(NuvioTheme.spacing.md).fillMaxWidth()
            .overFilm(RoundedCornerShape(NuvioTheme.skin.parts.dialogCorner), DpOffset(NuvioTheme.spacing.md, NuvioTheme.spacing.md), DpSize(PHONE_WIDTH.dp / THUMB_CLOSER, THUMB_TALL.dp)).padding(NuvioTheme.spacing.md),
        Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        repeat(2) { i ->
            Row(Modifier.fillMaxWidth().nuvioRowLook(i == 0, rest = NuvioTheme.colors.BackgroundCard).padding(NuvioTheme.spacing.sm), Arrangement.End) { NuvioSwitch(i == 0) }
        }
    }
}

@Composable
private fun IconRail(modifier: Modifier, at: DpOffset, film: DpSize) = Column(
    modifier.overFilm(RoundedCornerShape(NuvioTheme.radii.xl), at, film).padding(vertical = NuvioTheme.spacing.sm),
    verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
) {
    MENU_ICONS.take(RAIL_ICONS).forEachIndexed { i, icon ->
        val here = i == 0
        Box(Modifier.size(44.dp).background(if (here) skinNavFill(true, NuvioTheme.colors.FocusBackground) else Color.Transparent, CircleShape), Alignment.Center) {
            Icon(icon, null, Modifier.size(NuvioTheme.spacing.xl), tint = if (here) skinNavContent(true, NuvioTheme.colors.TextPrimary) else NuvioTheme.skin.navIcon ?: NuvioTheme.colors.TextSecondary)
        }
    }
}

/** An open menu: a pressed and a resting button, and a highlighted row above one at rest. [tight]: in a small picture. */
@Composable
private fun Choices(modifier: Modifier, at: DpOffset, film: DpSize, tight: Boolean = false) = Column(
    modifier.overFilm(RoundedCornerShape(NuvioTheme.skin.parts.dialogCorner), at, film).padding(if (tight) NuvioTheme.spacing.md else NuvioTheme.spacing.lg),
    verticalArrangement = if (tight) Arrangement.SpaceEvenly else Arrangement.spacedBy(NuvioTheme.spacing.sm)
) {
    // The pressed one is a little bigger
    Row(Modifier.padding(horizontal = NuvioTheme.spacing.xs), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        NuvioButtonLook(stringResource(R.string.hero_play), true, icon = Icons.Filled.PlayArrow, primary = true)
        NuvioButtonLook(stringResource(R.string.nav_library), false)
    }
    listOf(R.string.playback_section_subtitles, R.string.playback_section_up_next).forEachIndexed { i, title ->
        Row(
            Modifier.fillMaxWidth().nuvioRowLook(i == 0, rest = NuvioTheme.colors.BackgroundCard).padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            NuvioSwitch(i == 0)
        }
    }
}

/** A panel that lies [at] a place over the drawn [film]: a theme that blurs what is behind its panels shows the film's colours, run together. */
@Composable
private fun Modifier.overFilm(shape: Shape, at: DpOffset, film: DpSize): Modifier {
    val panel = NuvioTheme.skin.panel
    if (panel?.frost != true) return skinPanel(shape, kind = SkinPanelKind.RESTING)
    val night = NuvioTheme.colors.BackgroundElevated
    return clip(shape).drawWithCache {
        val left = if (layoutDirection == LayoutDirection.Ltr) at.x.toPx() else film.width.toPx() - at.x.toPx() - size.width
        val area = Size(film.width.toPx(), film.height.toPx())
        val sky = Brush.verticalGradient(
            0f to ThemeColors.Violet.secondaryVariant, 0.3f to ThemeColors.Rose.secondary, 0.6f to lerp(ThemeColors.Amber.focusRing, ThemeColors.Rose.secondary, 0.5f), 1f to night,
            endY = area.height
        )
        val sun = Brush.radialGradient(listOf(ThemeColors.Amber.focusRing, Color.Transparent), Offset(area.width * SUN_AT, area.height * 0.5f), area.height * 0.45f)
        onDrawBehind {
            translate(-left, -at.y.toPx()) {
                drawRect(sky, size = area)
                drawRect(sun, size = area)
            }
            drawRect(panel.fillOverFrost)
        }
    }.border(NuvioTheme.spacing.hairline, panel.rim, shape)
}

private const val TV_CLOSER = 2.6f
private const val RAIL_ICONS = 3
private const val WINDOW_TALL = 240f
private const val THUMB_CLOSER = 2.1f
private const val THUMB_TALL = 132f
private const val SUN_AT = 0.32f
private val RAIL_WIDTH = 60.dp
