package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.mobile.touchSizeAt
import com.nuvio.tv.ui.components.NuvioButtonLook
import com.nuvio.tv.ui.components.NuvioSectionHeading
import com.nuvio.tv.ui.components.NuvioSwitch
import com.nuvio.tv.ui.components.SkinPanelKind
import com.nuvio.tv.ui.components.nuvioRowLook
import com.nuvio.tv.ui.components.nuvioTileLook
import com.nuvio.tv.ui.components.skinNavContent
import com.nuvio.tv.ui.components.skinNavFill
import com.nuvio.tv.ui.components.skinPanel
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.mobile.BarStyle
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.nuvio.tv.ui.theme.ThemeColorPalette
import com.nuvio.tv.ui.theme.ThemeColors

/** What [ThemeHome] shows apart from its theme. */
internal data class HomeLook(
    /** A phone held upright, with the bar at the bottom. */
    val phone: Boolean = false,
    val layout: HomeLayout = HomeLayout.MODERN,
    /** The film at the top, for the layouts that can leave it out. */
    val hero: Boolean = true,
    /** Its picture behind the whole page. */
    val wideHero: Boolean = false,
    /** The floating menu, or the one down the side. */
    val modernMenu: Boolean = true,
    val menuShown: Boolean = true,
    val menuLines: Boolean = false,
    val menuLogo: Boolean = false,
    /** Null: the theme's own corner. */
    val corner: Dp? = null,
    val upright: Boolean = false,
    /** How wide the cards are beside the usual. */
    val cardScale: Float = 1f,
    val names: Boolean = true,
    /** The bar at the bottom of a phone. */
    val bar: BarStyle = BarStyle.STANDARD,
    /** What stands where the cards do. */
    val row: (@Composable () -> Unit)? = null,
    /** The piece with a line round it. */
    val marked: LookPiece? = null
)

/** A small screen, drawn at a TV's own sizes ([phone]: a phone's) and made smaller together. */
@Composable
internal fun MiniScreen(modifier: Modifier = Modifier, phone: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val frame = RoundedCornerShape(NuvioTheme.radii.xl)
    val width = if (phone) PHONE_WIDTH else TV_WIDTH
    val height = if (phone) PHONE_HEIGHT else TV_HEIGHT
    BoxWithConstraints(modifier.clearAndSetSemantics { }.aspectRatio(width / height).clip(frame).background(NuvioTheme.colors.Page).border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, frame)) {
        val small = Density(LocalDensity.current.density * (maxWidth.value / width), fontScale = 1f)
        CompositionLocalProvider(LocalDensity provides small, touchSizeAt(small)) { Box(Modifier.fillMaxSize(), content = content) }
    }
}

/** The line round the part a page is about. */
@Composable
internal fun Modifier.marked(on: Boolean, shape: Shape): Modifier =
    if (on) border(NuvioTheme.spacing.xs, NuvioTheme.focusRing.brush(), shape).padding(NuvioTheme.spacing.sm) else this // theme-check: ok: points at a part of a drawing

/** A small Home in the theme around it, called [name]: drawn only, with the shared parts. */
@Composable
internal fun ThemeHome(name: String, modifier: Modifier = Modifier, look: HomeLook = HomeLook()) = MiniScreen(modifier, look.phone) {
    val menuEnd = when {
        look.phone -> NuvioTheme.spacing.lg
        !look.menuShown -> NuvioTheme.spacing.xxl
        else -> CONTENT_START
    }
    val hero = look.hero
    if (hero) Scenery(
        ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber,
        when {
            look.phone -> Modifier.fillMaxWidth().height(360.dp).fadeDown()
            look.wideHero -> Modifier.fillMaxSize().fadeDown()
            else -> Modifier.align(Alignment.TopEnd).size(700.dp, 390.dp).fadeIntoPage()
        },
        // Clear of the menu, on the side it fades out to.
        flipped = LocalLayoutDirection.current == LayoutDirection.Rtl, sunAt = 0.4f
    )
    if (look.phone) {
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = NuvioTheme.spacing.lg).padding(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xl)) {
            if (hero) Hero(name, Modifier.fillMaxWidth(), details = false)
            Cards(Modifier, look, count = 2)
            if (!hero) Cards(Modifier, look, count = 2, again = true)
        }
        BottomBar(look, Modifier.align(Alignment.BottomCenter))
        return@MiniScreen
    }
    if (look.menuShown) SideMenu(look, Modifier.align(Alignment.CenterStart))
    if (hero) Hero(name, Modifier.padding(start = menuEnd, top = 72.dp).width(400.dp))
    if (look.marked == LookPiece.QUICK_SETTINGS) QuickPanel(Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.lg).marked(true, RoundedCornerShape(NuvioTheme.skin.parts.dialogCorner)).width(330.dp))
    else if (look.marked == null) Menu(Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.xxl).width(280.dp))
    Column(
        Modifier.align(if (hero) Alignment.BottomStart else Alignment.TopStart).padding(start = menuEnd, end = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl, bottom = NuvioTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xl)
    ) {
        Cards(Modifier.marked(look.marked == LookPiece.POSTERS || look.marked == LookPiece.APPS, RoundedCornerShape(NuvioTheme.radii.lg)), look)
        if (!hero) Cards(Modifier, look, again = true)
    }
}

/** The bar at the bottom of a phone, in its style. */
@Composable
private fun BottomBar(look: HomeLook, modifier: Modifier) {
    val floats = look.bar.floats
    val named = look.bar != BarStyle.CLASSIC && look.bar != BarStyle.COMPACT
    val shape = if (floats) CircleShape else RectangleShape
    Row(
        modifier.then(if (floats) Modifier.padding(NuvioTheme.spacing.md) else Modifier)
            .then(if (look.bar == BarStyle.COMPACT) Modifier else Modifier.fillMaxWidth())
            .marked(look.marked == LookPiece.MENU_BAR, shape)
            .skinPanel(shape, kind = SkinPanelKind.RESTING).padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs)
            .padding(bottom = if (floats) 0.dp else NuvioTheme.spacing.md), // The names stay clear of the screen's round corners
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MENU_ICONS.forEachIndexed { i, icon ->
            Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                MenuIcon(icon, here = i == 0)
                if (named) Text(stringResource(MENU_NAMES[i]), style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun MenuIcon(icon: ImageVector, here: Boolean) = Box(
    Modifier.size(44.dp).background(if (here) skinNavFill(false, NuvioTheme.colors.FocusBackground, selected = true) else Color.Transparent, CircleShape),
    contentAlignment = Alignment.Center
) {
    Icon(
        icon, null, Modifier.size(NuvioTheme.spacing.xl),
        tint = if (here) skinNavContent(false, NuvioTheme.colors.TextPrimary, selected = true) else NuvioTheme.skin.navIcon ?: NuvioTheme.colors.TextSecondary
    )
}

@Composable
private fun SideMenu(look: HomeLook, modifier: Modifier) {
    val floats = look.modernMenu
    val shape = if (floats) CircleShape else RectangleShape
    val body = when {
        !floats -> Modifier.fillMaxHeight().background(NuvioTheme.colors.BackgroundElevated)
        NuvioTheme.skin.sideMenuPill || look.marked == LookPiece.SIDEBAR -> Modifier.skinPanel(CircleShape, kind = SkinPanelKind.RESTING)
        else -> Modifier
    }
    Column(
        modifier.padding(start = if (floats) NuvioTheme.spacing.lg else 0.dp).marked(look.marked == LookPiece.SIDEBAR, shape).then(body).padding(NuvioTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (look.menuLogo) com.nuvio.tv.ui.components.LauncherLogo(Modifier.width(44.dp))
        MENU_ICONS.forEachIndexed { i, icon ->
            if (look.menuLines && i == 2) Box(Modifier.width(NuvioTheme.spacing.xl).height(NuvioTheme.spacing.hairline).background(NuvioTheme.colors.TextTertiary))
            MenuIcon(icon, here = i == 0)
        }
    }
}

@Composable
internal fun Hero(name: String, modifier: Modifier, details: Boolean = true, buttons: Boolean = true) = Column(modifier, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
    Text(name, style = MaterialTheme.typography.displaySmall, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(
        listOf(R.string.genre_adventure, R.string.genre_fantasy, R.string.genre_family).map { stringResource(it) }.joinToString("  ·  "),
        style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextSecondary
    )
    if (buttons) Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        NuvioButtonLook(stringResource(R.string.hero_play), false, icon = Icons.Filled.PlayArrow, primary = true)
        if (details) NuvioButtonLook(stringResource(R.string.tmdb_details_title), false)
    }
}

/** An open menu: a highlighted button, a highlighted row and one at rest. */
@Composable
private fun Menu(modifier: Modifier) = Column(
    modifier.skinPanel(RoundedCornerShape(NuvioTheme.skin.parts.dialogCorner), kind = SkinPanelKind.OVER_VIDEO).padding(NuvioTheme.skin.parts.panelRoom),
    verticalArrangement = Arrangement.spacedBy(NuvioTheme.skin.parts.menuGap)
) {
    NuvioButtonLook(stringResource(R.string.nav_settings), true, Modifier.fillMaxWidth())
    MenuRow(true) { NuvioSwitch(true) }
    MenuRow(false) { NuvioSwitch(false) }
}

@Composable
private fun MenuRow(lit: Boolean, end: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().nuvioRowLook(lit, rest = NuvioTheme.colors.BackgroundCard).padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.md),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        stringResource(if (lit) R.string.playback_section_subtitles else R.string.playback_section_up_next), Modifier.weight(1f),
        style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
    )
    end()
}

/** Quick Settings, open: the time and its tiles. */
@Composable
private fun QuickPanel(modifier: Modifier) = Column(
    modifier.skinPanel(RoundedCornerShape(NuvioTheme.skin.parts.dialogCorner), kind = SkinPanelKind.OVER_VIDEO).padding(NuvioTheme.spacing.xl),
    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("8:15", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary) // theme-check: ok: a time in a drawing
        Icon(Icons.Filled.Settings, null, Modifier.size(NuvioTheme.spacing.xl), tint = NuvioTheme.colors.TextPrimary)
    }
    listOf(R.string.apps_title, R.string.nav_library, R.string.quick_settings_screensaver, R.string.nav_search, R.string.nav_settings, R.string.nav_home).chunked(2).forEachIndexed { line, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
            pair.forEachIndexed { i, title ->
                Text(
                    stringResource(title), Modifier.weight(1f).nuvioRowLook(line == 0 && i == 0, rest = NuvioTheme.colors.BackgroundCard).padding(NuvioTheme.spacing.md),
                    style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Cards(modifier: Modifier, look: HomeLook, count: Int = SHOWS.size, again: Boolean = false) = Column(modifier, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
    NuvioSectionHeading(stringResource(if (again) R.string.nav_series else if (look.row != null) R.string.apps_title else R.string.continue_watching))
    look.row?.takeIf { !again }?.let { it(); return@Column }
    val corner = RoundedCornerShape(look.corner ?: NuvioTheme.radii.lg)
    val tall = look.upright || look.layout == HomeLayout.GRID
    val shows = List((if (tall) count + 2 else count)) { SHOWS[(it + if (again) 1 else 0) % SHOWS.size] }
    Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
        shows.forEachIndexed { i, (genre, colors) ->
            Column((if (look.cardScale == 1f) Modifier.weight(1f) else Modifier.width((if (tall) 118.dp else 184.dp) * look.cardScale)).nuvioTileLook(i == 0 && !again, corner, NuvioTheme.colors.BackgroundCard)) {
                Box(Modifier.fillMaxWidth().height((if (tall) 150.dp else 104.dp) * look.cardScale)) {
                    Scenery(colors[0], colors[1], colors[2], Modifier.fillMaxSize(), flipped = i % 2 == 1)
                    if (!again) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth((0.75f - i * 0.15f).coerceAtLeast(0.1f)).height(NuvioTheme.spacing.xs).background(NuvioTheme.colors.Secondary))
                }
                if (look.names) Column(Modifier.padding(horizontal = NuvioTheme.spacing.md, vertical = NuvioTheme.spacing.sm)) {
                    Text(stringResource(genre), style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.nav_series), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
                }
            }
        }
    }
}

/** A made-up film's picture: hills under a low sun, from [sky] down through [glow] to [sun]. */
@Composable
internal fun Scenery(sky: ThemeColorPalette, glow: ThemeColorPalette, sun: ThemeColorPalette, modifier: Modifier, flipped: Boolean = false, sunAt: Float = 0.62f) {
    val night = NuvioTheme.colors.BackgroundElevated
    Box(modifier.drawWithCache {
        val (w, h) = size
        val dusk = Brush.verticalGradient(0f to lerp(sky.secondaryVariant, night, 0.35f), 0.45f to glow.secondary, 0.8f to sun.focusRing)
        val halo = Brush.radialGradient(listOf(sun.focusRing.copy(alpha = 0.9f), Color.Transparent), Offset(w * sunAt, h * 0.5f), h * 0.45f)
        val hills = HILLS.map { (from, curve, to) ->
            Path().apply {
                moveTo(0f, h * from)
                cubicTo(w * 0.25f, h * (from - curve), w * 0.4f, h * (from + curve), w * 0.6f, h * (from + to) / 2f)
                cubicTo(w * 0.75f, h * (to - curve), w * 0.9f, h * (to - curve / 2f), w, h * to)
                lineTo(w, h); lineTo(0f, h); close()
            }
        }
        onDrawBehind {
            scale(if (flipped) -1f else 1f, 1f) {
                drawRect(dusk)
                drawRect(halo)
                drawCircle(lerp(sun.focusRing, Color.White, 0.6f), h * 0.12f, Offset(w * sunAt, h * 0.5f)) // theme-check: ok: the sun in a drawn picture
                hills.forEachIndexed { i, hill -> drawPath(hill, lerp(glow.secondaryVariant, lerp(sky.secondaryVariant, Color.Black, 0.75f), (i + 1f) / hills.size)) } // theme-check: ok: a drawn picture's shade
            }
        }
    })
}

/** The picture runs out into the page, whatever the page is painted with. */
internal fun Modifier.fadeIntoPage() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
    val fromStart = if (layoutDirection == LayoutDirection.Ltr) 0f to size.width * 0.7f else size.width to size.width * 0.3f
    val side = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), fromStart.first, fromStart.second) // theme-check: ok: a mask, never seen
    val down = Brush.verticalGradient(0.35f to Color.Black, 1f to Color.Transparent) // theme-check: ok: a mask, never seen
    onDrawWithContent {
        drawContent()
        drawRect(side, blendMode = BlendMode.DstIn)
        drawRect(down, size = Size(size.width, size.height), blendMode = BlendMode.DstIn)
    }
}

/** The picture runs out into the page at its foot only. */
internal fun Modifier.fadeDown() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
    val down = Brush.verticalGradient(0.35f to Color.Black, 1f to Color.Transparent) // theme-check: ok: a mask, never seen
    onDrawWithContent {
        drawContent()
        drawRect(down, blendMode = BlendMode.DstIn)
    }
}

private const val TV_WIDTH = 960f
private const val TV_HEIGHT = 540f
private const val PHONE_WIDTH = 360f
private const val PHONE_HEIGHT = 640f
private val CONTENT_START = 104.dp

/** Each hill's height at the start, its swell, and its height at the end, down the picture. */
private val HILLS = listOf(Triple(0.62f, 0.16f, 0.58f), Triple(0.76f, 0.12f, 0.70f), Triple(0.84f, 0.08f, 0.90f))

private val MENU_ICONS = listOf(com.nuvio.tv.ui.components.MenuHomeIcon, Icons.Filled.Search, Icons.Filled.LiveTv, Icons.Filled.VideoLibrary, Icons.Filled.Settings)
private val MENU_NAMES = listOf(R.string.nav_home, R.string.nav_search, R.string.home_rows_type_live, R.string.nav_library, R.string.nav_settings)

internal val SHOWS = listOf(
    R.string.genre_adventure to listOf(ThemeColors.Ocean, ThemeColors.Rose, ThemeColors.Amber),
    R.string.genre_mystery to listOf(ThemeColors.Ocean, ThemeColors.Emerald, ThemeColors.Ocean),
    R.string.genre_drama to listOf(ThemeColors.Crimson, ThemeColors.Crimson, ThemeColors.Amber),
    R.string.genre_fantasy to listOf(ThemeColors.Violet, ThemeColors.Violet, ThemeColors.Rose)
)
