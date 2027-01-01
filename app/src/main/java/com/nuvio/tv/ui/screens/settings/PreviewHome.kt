package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.BackgroundMode
import com.nuvio.tv.domain.model.CardDepthSurface
import com.nuvio.tv.domain.model.ContinueWatchingCardStyle
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import com.nuvio.tv.ui.components.NuvioButtonLook
import com.nuvio.tv.ui.components.nuvioCardDepth
import com.nuvio.tv.ui.components.nuvioTileLook
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColors

/** Themes & Look > Home: the top of Home, as its layout and its names and ratings make it. */
@Composable
internal fun HomePreview(layout: LayoutSettingsUiState, phone: Boolean, modifier: Modifier) {
    val ratings = layout.homeImdbRatingsVisibility.showRatings
    val change = rememberLastChange(
        "layout" to layout.selectedLayout, "landing" to layout.modernHeroLandingEnabled, "centred" to layout.heroLandingCentredRowEnabled,
        "wide" to layout.modernHeroFullScreenBackdropEnabled, "background" to layout.homeBackgroundMode, "glow" to layout.classicFocusGradientEnabled,
        "hero" to layout.heroSectionEnabled, "addon" to layout.catalogAddonNameEnabled, "type" to layout.catalogTypeSuffixEnabled, "ratings" to ratings
    )
    val modern = layout.selectedLayout == HomeLayout.MODERN
    // The carousel is what Home opens on; the other choices are about the page under it.
    val landing = modern && layout.modernHeroLandingEnabled && (change.key == null || change.key in setOf("layout", "landing", "centred"))
    val hero = modern || layout.heroSectionEnabled
    PreviewWindow(modifier, phone) {
        val edge = if (phone) NuvioTheme.spacing.lg else NuvioTheme.spacing.xl
        if (hero) HomeFilm(landing || modern && layout.modernHeroFullScreenBackdropEnabled, phone, layout.homeBackgroundMode.takeIf { modern && !landing } ?: BackgroundMode.NORMAL)
        if (layout.selectedLayout == HomeLayout.CLASSIC && layout.classicFocusGradientEnabled) Box(
            Modifier.fillMaxSize().background(Brush.horizontalGradient(0.35f to Color.Transparent, 1f to ThemeColors.Rose.secondary.copy(alpha = 0.55f)))
        )
        if (change.line.value > 0f) Box(Modifier.fillMaxSize().padding(NuvioTheme.spacing.sm).pointsTo(change, "layout", "landing", "wide", "background", "glow"))
        Column(Modifier.fillMaxSize().padding(start = edge, top = edge), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
            val grid = layout.selectedLayout == HomeLayout.GRID
            if (hero && (!phone || !grid || change.key == "hero")) Column( // Low as it is, a phone's shows the grid itself
                (if (landing) Modifier.weight(1f) else if (modern && !phone) Modifier.height(150.dp) else Modifier).pointsTo(change, "hero"),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs, if (landing) Alignment.Bottom else Alignment.Top)
            ) {
                PreviewText(stringResource(SHOWS[0].first), MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                Row(Modifier.pointsTo(change, "ratings"), Arrangement.spacedBy(NuvioTheme.spacing.sm), Alignment.CenterVertically) {
                    if (ratings) PreviewScore(SCORE)
                    PreviewText(stringResource(R.string.type_movie), MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
                }
                if (!phone || landing) NuvioButtonLook(stringResource(R.string.hero_play), false, icon = Icons.Filled.PlayArrow, primary = true)
            }
            if (landing) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(NuvioTheme.spacing.xs, Alignment.CenterHorizontally)) {
                repeat(4) { Box(Modifier.size(6.dp).background(if (it == 0) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextTertiary, CircleShape)) }
            }
            val centred = landing && layout.heroLandingCentredRowEnabled
            Column(
                (if (landing) Modifier.height(if (phone) 62.dp else 84.dp) else Modifier).fillMaxWidth(),
                horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
            ) {
                RowName(layout, modern, change)
                HomeCards(layout.selectedLayout, phone, landing, ratings, Modifier.pointsTo(change, "centred"), change)
            }
        }
    }
}

/** The film behind Home's top. */
@Composable
private fun BoxScope.HomeFilm(wide: Boolean, phone: Boolean, background: BackgroundMode) = when {
    background == BackgroundMode.DOMINANT_COLOR -> Box(Modifier.fillMaxSize().alpha(0.5f).background(ThemeColors.Rose.secondaryVariant))
    else -> Scenery(
        ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber,
        if (wide || phone || background == BackgroundMode.CINEMATIC) Modifier.fillMaxSize().fadeDown() else Modifier.align(Alignment.TopEnd).size(430.dp, 240.dp).fadeIntoPage(), sunAt = 0.6f
    )
}

/** A row's name, with its add-on and its type where those are shown. */
@Composable
private fun RowName(layout: LayoutSettingsUiState, modern: Boolean, change: LastChange) = Column(Modifier.pointsTo(change, "addon", "type")) {
    val name = stringResource(R.string.tmdb_entity_rail_popular)
    PreviewText(if (layout.catalogTypeSuffixEnabled) name + " - " + stringResource(R.string.type_movie) else name, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
    if (!modern && layout.catalogAddonNameEnabled) PreviewText(stringResource(R.string.catalog_from_addon, ADDON), MaterialTheme.typography.labelMedium, color = NuvioTheme.colors.TextTertiary)
}

@Composable
private fun HomeCards(layout: HomeLayout, phone: Boolean, landing: Boolean, ratings: Boolean, modifier: Modifier, change: LastChange) {
    val grid = layout == HomeLayout.GRID
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        repeat(if (grid) 2 else 1) { line ->
            PreviewRow {
                repeat(if (landing) 3 else if (phone) 6 else 9) { i ->
                    FilmCard(i + line, if (grid) (if (phone) 62.dp else 84.dp) else 96.dp, if (grid) (if (phone) 86.dp else 118.dp) else 138.dp, lit = i == 0 && line == 0 && !landing) {
                        if (ratings && !landing) PreviewScore(
                            SCORES[(i + line) % SCORES.size],
                            Modifier.align(Alignment.TopStart).padding(NuvioTheme.spacing.xs).pointsTo(change, "ratings")
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(NuvioTheme.radii.sm)).padding(horizontal = NuvioTheme.spacing.xs) // theme-check: ok: over a picture
                        )
                    }
                }
            }
        }
    }
}

/** Themes & Look > Posters & Cards: a row of posters, and Continue Watching, at the sizes and corners picked. */
@Composable
internal fun CardsPreview(layout: LayoutSettingsUiState, phone: Boolean, modifier: Modifier) {
    val modern = layout.selectedLayout == HomeLayout.MODERN
    val names = if (modern) layout.modernPosterLabelsEnabled else layout.posterLabelsEnabled
    val depth = layout.cardDepthStyle
    val change = rememberLastChange(
        "width" to layout.posterCardWidthDp, "corner" to layout.posterCardCornerRadiusDp, "landscape" to layout.modernLandscapePostersEnabled, "logo" to layout.alwaysShowLandscapeClearlogo,
        "saved" to layout.showLibraryBadge, "names" to names, "expand" to layout.focusedPosterBackdropExpandEnabled, "watching" to layout.continueWatchingCardStyle, "depth" to depth
    )
    val touch = rememberIsPhoneDevice()
    val landscape = layout.modernLandscapePostersEnabled || change.key == "logo"
    val opens = layout.focusedPosterBackdropExpandEnabled && !landscape && !touch && layout.selectedLayout != HomeLayout.GRID
    val shape = RoundedCornerShape(layout.posterCardCornerRadiusDp.dp) // theme-check: ok: the corner picked
    PreviewWindow(modifier, phone) {
        Column(Modifier.fillMaxSize().padding(start = PREVIEW_ROOM, top = NuvioTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
            val watching = layout.continueWatchingEnabled && (!phone || change.key == "watching")
            if (watching) {
                PreviewText(stringResource(R.string.continue_watching), MaterialTheme.typography.titleMedium)
                PreviewRow(Modifier.pointsTo(change, "watching", "depth")) { repeat(5) { WatchingCard(it, layout) } }
            }
            if (!phone || !watching) {
                PreviewText(stringResource(R.string.tmdb_entity_rail_popular), MaterialTheme.typography.titleMedium)
                val width = layout.posterCardWidthDp.dp * CARD_SCALE
                val height = width * 1.5f
                PreviewRow {
                    repeat(7) { i ->
                        val open = opens && i == 0
                        Column(Modifier.pointsTo(change, "width", "corner", "landscape", "logo", "names", "depth", shape = shape), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
                            FilmCard(
                                i, if (landscape) width * 1.6f else if (open) height * 1.6f else width, if (landscape) width * 0.9f else height,
                                (if (open) Modifier.pointsTo(change, "expand", shape = shape) else Modifier).nuvioCardDepth(shape, CardDepthSurface.POSTERS, depth), shape, lit = i == 0
                            ) {
                                if (landscape && layout.alwaysShowLandscapeClearlogo) PreviewText(
                                    stringResource(SHOWS[i % SHOWS.size].first).uppercase(), MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.sm), color = Color.White // theme-check: ok: over a picture
                                )
                                if (layout.showLibraryBadge && i % 3 == 0) Icon(
                                    Icons.Filled.Bookmark, null, Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.xs).pointsTo(change, "saved").size(20.dp), tint = NuvioTheme.colors.Secondary
                                )
                            }
                            if (names) PreviewText(stringResource(SHOWS[i % SHOWS.size].first), MaterialTheme.typography.labelMedium, Modifier.width(width))
                        }
                    }
                }
            }
        }
    }
}

/** A Continue Watching card in the style picked. */
@Composable
private fun WatchingCard(i: Int, layout: LayoutSettingsUiState) {
    val shape = RoundedCornerShape(layout.posterCardCornerRadiusDp.dp) // theme-check: ok: the corner picked
    val edge = Modifier.nuvioCardDepth(shape, CardDepthSurface.CONTINUE_WATCHING, layout.cardDepthStyle)
    val words = @Composable { mod: Modifier ->
        Column(mod) {
            PreviewText(stringResource(SHOWS[i % SHOWS.size].first), MaterialTheme.typography.labelLarge)
            PreviewText(stringResource(R.string.mpb_min_left, 20 + i * 6), MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextSecondary)
        }
    }
    when (layout.continueWatchingCardStyle) {
        ContinueWatchingCardStyle.WIDE -> Row(edge.size(210.dp, 80.dp).nuvioTileLook(false, shape, NuvioTheme.colors.BackgroundCard), verticalAlignment = Alignment.CenterVertically) { // theme-check: ok: a drawing
            FilmCard(i, 84.dp, 80.dp, shape = RoundedCornerShape(0.dp)) { Watched(i) } // theme-check: ok: inside the card's own corner
            words(Modifier.padding(NuvioTheme.spacing.md))
        }
        ContinueWatchingCardStyle.POSTER -> FilmCard(i, 74.dp, 108.dp, edge, shape) { Watched(i) }
        else -> Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
            FilmCard(i, 142.dp, 80.dp, edge, shape) { Watched(i) }
            words(Modifier.width(142.dp))
        }
    }
}

@Composable
private fun BoxScope.Watched(i: Int) =
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.7f - (i % 4) * 0.14f).height(NuvioTheme.spacing.xs).background(NuvioTheme.colors.Secondary))

private const val SCORE = "8.1"
internal val SCORES = listOf("8.1", "7.4", "6.9", "7.8")
private const val CARD_SCALE = 0.78f
