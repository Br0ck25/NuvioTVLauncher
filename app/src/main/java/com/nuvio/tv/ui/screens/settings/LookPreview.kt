package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.AppNameMode
import com.nuvio.tv.core.apps.AppTileShape
import com.nuvio.tv.core.apps.rememberAppNameMode
import com.nuvio.tv.core.apps.rememberAppTileShape
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.domain.model.BackgroundMode
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.domain.model.SidebarGlass
import com.nuvio.tv.domain.model.SkinPiece
import com.nuvio.tv.launcher.rememberMenuLogoShown
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.mobile.MobileAppBar
import com.nuvio.tv.mobile.rememberIsMobileView
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import com.nuvio.tv.mobile.rememberMenuBlurs
import com.nuvio.tv.ui.components.LauncherLogo
import com.nuvio.tv.ui.components.NuvioSectionHeading
import com.nuvio.tv.ui.components.nuvioRowLook
import com.nuvio.tv.ui.components.nuvioTileLook
import com.nuvio.tv.ui.screens.home.HomeSize
import com.nuvio.tv.ui.screens.player.SUBTITLE_BASE_TEXT_SP
import com.nuvio.tv.ui.screens.player.StyledSubtitleText
import com.nuvio.tv.ui.screens.player.rememberSubtitleFontFamily
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.SkinPreview
import com.nuvio.tv.ui.theme.ThemeColors

/** The [piece] as its settings make it, in the theme it wears. */
@Composable
internal fun LookPreview(piece: LookPiece, layout: LayoutSettingsUiState, theme: ThemeSettingsUiState, live: LiveTvSettings, modifier: Modifier = Modifier) {
    if (piece == LookPiece.PHONE) return PhonePreview(theme, modifier)
    val phone = rememberIsMobileView()
    val name = theme.launcherSkin.shownName()
    SkinPreview(if (piece == LookPiece.SETTINGS) theme.skinOf(SkinPiece.SETTINGS) else theme.launcherSkin) {
        when (piece) {
            LookPiece.TITLE_PAGES -> TitlePage(layout, modifier)
            LookPiece.SETTINGS -> SettingsPage(modifier)
            LookPiece.LIVE_TV -> Guide(live, modifier)
            LookPiece.PLAYER -> {
                val player by hiltViewModel<LookViewModel>().playerSettings.collectAsStateWithLifecycle()
                Player(player, modifier)
            }
            LookPiece.APP_ICON -> {
                val icon by hiltViewModel<ThemeSettingsViewModel>().appIconState.collectAsStateWithLifecycle()
                MiniScreen(modifier) { LauncherLogo(Modifier.align(Alignment.Center).width(380.dp), icon.selected) }
            }
            LookPiece.SCREENSAVER -> MiniScreen(modifier) {
                Scenery(ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber, Modifier.fillMaxSize(), sunAt = 0.6f)
                Hero(name, Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.xxl).width(400.dp), buttons = false)
            }
            else -> ThemeHome(name, modifier, homeLook(piece, layout, live, phone).copy(ownSkins = theme.ownSkins))
        }
    }
}

@Composable
private fun homeLook(piece: LookPiece, layout: LayoutSettingsUiState, live: LiveTvSettings, phone: Boolean): HomeLook {
    val touch = rememberIsPhoneDevice()
    val logo by rememberMenuLogoShown()
    val size = if (piece == LookPiece.TEXT && !phone) HomeSize.remembered().interfacePercent / 100f else 1f
    val modern = layout.selectedLayout == HomeLayout.MODERN
    val base = HomeLook(phone = phone, modernMenu = layout.modernSidebarEnabled || touch, marked = piece)
    return when (piece) {
        LookPiece.SIDEBAR -> base.copy(
            wideHero = true, menuGlass = layout.shownSidebarGlass.takeIf { base.modernMenu && rememberMenuBlurs() } ?: SidebarGlass.NONE,
            menuShown = touch || !layout.sidebarCollapsedByDefault, menuLines = live.sideMenuLine, menuLogo = logo && !touch)
        LookPiece.MENU_BAR -> base.copy(bar = MobileAppBar.style(LocalContext.current))
        LookPiece.APPS -> base.copy(row = { AppTiles() })
        LookPiece.TEXT -> base.copy(cardScale = size)
        LookPiece.HOME, LookPiece.POSTERS -> base.copy(
            layout = layout.selectedLayout,
            hero = modern || layout.heroSectionEnabled,
            wideHero = layout.modernHeroFullScreenBackdropEnabled || layout.homeBackgroundMode == BackgroundMode.CINEMATIC,
            corner = layout.posterCardCornerRadiusDp.dp,
            upright = !(modern && layout.modernLandscapePostersEnabled),
            cardScale = layout.posterCardWidthDp / 126f,
            names = if (modern) layout.modernPosterLabelsEnabled else layout.posterLabelsEnabled
        )
        else -> base
    }
}

/** A movie's page: its picture as Background Mode has it, and a row of episodes. */
@Composable
private fun TitlePage(layout: LayoutSettingsUiState, modifier: Modifier) = MiniScreen(modifier) {
    when (layout.detailBackgroundMode) {
        BackgroundMode.NORMAL -> Scenery(ThemeColors.Ocean, ThemeColors.Emerald, ThemeColors.Amber, Modifier.align(Alignment.TopEnd).size(700.dp, 390.dp).fadeIntoPage(), sunAt = 0.5f)
        BackgroundMode.CINEMATIC -> Scenery(ThemeColors.Ocean, ThemeColors.Emerald, ThemeColors.Amber, Modifier.fillMaxSize().fadeDown(), sunAt = 0.5f)
        BackgroundMode.DOMINANT_COLOR -> Box(Modifier.fillMaxSize().alpha(0.35f).background(ThemeColors.Ocean.focusBackground))
    }
    Hero(stringResource(R.string.nav_series), Modifier.padding(start = NuvioTheme.spacing.xxl, top = 72.dp).width(400.dp))
    Column(Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.xxl), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        NuvioSectionHeading(stringResource(R.string.layout_detail_group_episodes))
        Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
            SHOWS.forEachIndexed { i, (_, colors) ->
                val hidden = i > 0 && layout.blurUnwatchedEpisodes
                Box(Modifier.weight(1f).height(110.dp).nuvioTileLook(i == 0, RoundedCornerShape(NuvioTheme.radii.lg), NuvioTheme.colors.BackgroundCard)) { // theme-check: ok: a drawing
                    Scenery(colors[0], colors[1], colors[2], Modifier.fillMaxSize().alpha(if (hidden) 0.25f else 1f))
                }
            }
        }
    }
}

/** A settings page: its list, and the rows beside it. */
@Composable
private fun SettingsPage(modifier: Modifier) = MiniScreen(modifier) {
    Row(Modifier.fillMaxSize().padding(NuvioTheme.spacing.xxl), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xl)) {
        Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
            listOf(R.string.appearance_title, R.string.layout_section_content, R.string.settings_playback, R.string.settings_advanced).forEachIndexed { i, title -> MiniRow(stringResource(title), i == 0) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
            Text(stringResource(R.string.appearance_title), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary)
            listOf(R.string.look_black_background, R.string.appearance_font, R.string.look_posters, R.string.look_title_pages).forEachIndexed { i, title ->
                MiniRow(stringResource(title), i == 1, card = true)
            }
        }
    }
}

@Composable
private fun MiniRow(title: String, lit: Boolean, card: Boolean = false) = Text(
    title, Modifier.fillMaxWidth().nuvioRowLook(lit, rest = if (card) NuvioTheme.colors.BackgroundCard else androidx.compose.ui.graphics.Color.Transparent).padding(NuvioTheme.spacing.lg),
    style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
)

/** Live TV's guide with the parts its settings leave in. */
@Composable
private fun Guide(live: LiveTvSettings, modifier: Modifier) = MiniScreen(modifier) {
    Scenery(ThemeColors.Ocean, ThemeColors.Violet, ThemeColors.Rose, Modifier.fillMaxSize())
    Box(Modifier.fillMaxSize().alpha(when (live.guideInfoBackground) { "solid" -> 0.96f; "darker" -> 0.85f; else -> 0.7f }).background(NuvioTheme.colors.Page))
    Column(Modifier.fillMaxSize().padding(NuvioTheme.spacing.xl), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        val top = if (live.smallHeader) 110.dp else 170.dp
        if (live.showProgramDetails || live.showPreview) Row(Modifier.fillMaxWidth().height(top), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
            if (live.showProgramDetails) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                Text(stringResource(SHOWS[0].first), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
                Text(stringResource(R.string.nav_series), style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
            } else Spacer(Modifier.weight(1f))
            if (live.showPreview) Scenery(ThemeColors.Crimson, ThemeColors.Rose, ThemeColors.Amber, Modifier.width(if (live.smallHeader) 190.dp else 290.dp).fillMaxHeight())
        }
        repeat(6) { line -> GuideLine(live, line) }
    }
    if (live.showNowLine) Box(Modifier.padding(start = 460.dp).fillMaxHeight().width(NuvioTheme.spacing.xxs).background(NuvioTheme.colors.Secondary))
}

@Composable
private fun GuideLine(live: LiveTvSettings, line: Int) = Row(
    Modifier.fillMaxWidth().height(when (live.modernSize) { "compact" -> 38.dp; "large" -> 56.dp; "xlarge" -> 64.dp; else -> 48.dp }),
    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically
) {
    Row(Modifier.width(190.dp), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        if (live.showChannelNumbers) Text("${line + 1}", Modifier.width(NuvioTheme.spacing.xl), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        if (live.showChannelLogos) Box(Modifier.size(28.dp).background(NuvioTheme.colors.Secondary.copy(alpha = 1f - line * 0.12f), CircleShape))
        if (live.showChannelNames) Text(stringResource(R.string.home_rows_type_live), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
    }
    listOf(3f, 2f, 4f).let { if (line % 2 == 0) it else it.reversed() }.forEachIndexed { i, wide ->
        Box(
            Modifier.weight(wide).fillMaxHeight().nuvioRowLook(line == 1 && i == 0, rest = NuvioTheme.colors.BackgroundCard).padding(horizontal = NuvioTheme.spacing.md),
            contentAlignment = Alignment.CenterStart
        ) { Text(stringResource(SHOWS[(line + i) % SHOWS.size].first), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** A movie playing, with a subtitle in the chosen style. */
@Composable
private fun Player(settings: PlayerSettings, modifier: Modifier) = MiniScreen(modifier) {
    Scenery(ThemeColors.Violet, ThemeColors.Rose, ThemeColors.Amber, Modifier.fillMaxSize(), sunAt = 0.6f)
    if (settings.osdClockEnabled) Text(
        "8:15", Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.xxl), // theme-check: ok: a time in a drawing
        style = MaterialTheme.typography.headlineMedium, color = androidx.compose.ui.graphics.Color.White // theme-check: ok: over a video
    )
    val style = settings.subtitleStyle
    StyledSubtitleText(
        text = AnnotatedString(stringResource(R.string.sub_preview_text)),
        style = style,
        textSizePx = with(LocalDensity.current) { (SUBTITLE_BASE_TEXT_SP * style.size / 100f).sp.toPx() },
        fontFamily = rememberSubtitleFontFamily(style.fontId), // theme-check: ok: a preview in the chosen font
        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = NuvioTheme.spacing.xl).offset(y = -(24 + style.verticalOffset * 5).coerceIn(0, 380).dp)
    )
}

/** The apps row, in the tile style and with the names picked. */
@Composable
private fun AppTiles() {
    val shape = rememberAppTileShape()
    val names = rememberAppNameMode()
    val apps = listOf(R.string.home_rows_type_live to ThemeColors.Ocean, R.string.music_nav_label to ThemeColors.Rose, R.string.nav_library to ThemeColors.Emerald, R.string.nav_search to ThemeColors.Amber)
    val round = when (shape) {
        AppTileShape.CIRCLE, AppTileShape.PILL -> CircleShape
        AppTileShape.SQUARE -> RectangleShape
        else -> RoundedCornerShape(NuvioTheme.radii.lg)
    }
    val width = when (shape) { AppTileShape.BANNER -> 180.dp; AppTileShape.PILL -> 160.dp; else -> 100.dp }
    val height = if (shape == AppTileShape.PILL) 56.dp else 100.dp
    Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
        apps.forEachIndexed { i, (name, color) ->
            val label = @Composable { Text(stringResource(name), style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            val inside = shape == AppTileShape.BANNER || shape == AppTileShape.PILL
            Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                Box(Modifier.size(width, height).nuvioTileLook(i == 0, round, color.focusBackground), contentAlignment = Alignment.Center) { if (inside) label() } // theme-check: ok: a drawing
                if (!inside && (names == AppNameMode.ALWAYS || names == AppNameMode.FOCUSED && i == 0)) label()
            }
        }
    }
}
