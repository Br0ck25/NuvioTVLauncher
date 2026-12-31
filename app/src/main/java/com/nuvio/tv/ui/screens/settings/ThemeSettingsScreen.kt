package com.nuvio.tv.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.BlackBackground
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.domain.model.ThemeChoice
import com.nuvio.tv.launcher.SettingsCategoryLaunch
import com.nuvio.tv.mobile.rememberIsMobileView
import com.nuvio.tv.ui.components.NuvioRowCard
import com.nuvio.tv.ui.components.skinFocusFill
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.SkinPreview
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.accentBrush

@Composable
fun ThemeSettingsScreen(viewModel: ThemeSettingsViewModel = hiltViewModel(), onBackPress: () -> Unit, onOpenRoute: (String) -> Unit = {}) {
    BackHandler { onBackPress() }

    SettingsStandaloneScaffold(title = stringResource(R.string.appearance_title), subtitle = stringResource(R.string.appearance_subtitle)) {
        ThemeSettingsContent(viewModel = viewModel, onOpenRoute = onOpenRoute)
    }
}

/** Themes & Look: the theme and its color on top, and a tile for each piece of the app ([LookPiece]). */
@Composable
fun ThemeSettingsContent(
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null,
    essentialMode: Boolean = false,
    onOpenRoute: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val upright = rememberIsMobileView()
    var showMyThemes by remember { mutableStateOf(false) }
    var showBlackDialog by remember { mutableStateOf(false) }
    var showCustomThemeDialog by remember(uiState.customThemeGradientEnabled) { mutableStateOf(false) }
    var restoreCustomThemeFocus by remember { mutableStateOf(false) }
    // The piece whose page was opened: focus goes back to its tile, not to the themes.
    var returnPiece by rememberSaveable { mutableStateOf<String?>(null) }
    var leaving by remember { mutableStateOf(false) } // Not kept, so it is false again on the way back

    fun open(piece: LookPiece) {
        returnPiece = piece.name
        leaving = true
        onOpenRoute(Screen.LookPiece.createRoute(piece.name))
    }
    LaunchedEffect(Unit) {
        val asked = SettingsCategoryLaunch.pendingPiece ?: return@LaunchedEffect
        SettingsCategoryLaunch.pendingPiece = null
        open(asked)
    }

    val firstColorFocusRequester = remember { FocusRequester() }
    val customThemeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(showCustomThemeDialog, uiState.availableThemes) {
        if (AppTheme.CUSTOM !in uiState.availableThemes) {
            val wasEditing = showCustomThemeDialog
            showCustomThemeDialog = false
            restoreCustomThemeFocus = false
            if (wasEditing) firstColorFocusRequester.requestFocusAfterFrames()
        } else if (!showCustomThemeDialog && restoreCustomThemeFocus) {
            restoreCustomThemeFocus = false
            customThemeFocusRequester.requestFocusAfterFrames()
        }
    }

    val scroll = rememberScrollState()
    val skinRow = rememberLazyListState()
    val colorRow = rememberLazyListState()
    // The themes in use as the page opens: scrolled to, and the theme's picture is where focus lands.
    var initialSkin by remember { mutableStateOf<String?>(null) }
    val skins: List<ThemeChoice> = AppSkin.entries + uiState.myThemes
    val peek = with(LocalDensity.current) { NuvioTheme.spacing.xxl.roundToPx() } // Clear of the row's faded edge
    LaunchedEffect(uiState.themesLoaded) {
        if (!uiState.themesLoaded || initialSkin != null) return@LaunchedEffect
        initialSkin = uiState.launcherSkin.key
        colorRow.scrollToItem(uiState.availableThemes.indexOf(uiState.selectedTheme).coerceAtLeast(0), -peek)
        skinRow.scrollToItem(skins.indexOfFirst { it.key == initialSkin }.coerceAtLeast(0), -peek)
        initialFocusRequester?.requestFocusAfterFrames()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().settingsArrowRoom(scroll).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsDetailHeader(title = stringResource(R.string.appearance_title), subtitle = stringResource(R.string.appearance_subtitle))

            SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                ChoiceRow(skinRow, Modifier.settingsSearchTarget(stringResource(R.string.appearance_launcher_theme), enabled = true), firstOf(skins.size)) { first ->
                    itemsIndexed(skins, key = { _, skin -> skin.key }) { i, skin ->
                        ThemePicture(
                            skin = skin,
                            phone = upright,
                            isSelected = skin.key == uiState.launcherSkin.key,
                            onClick = { viewModel.onEvent(ThemeSettingsEvent.SelectLauncherSkin(skin)) },
                            modifier = Modifier
                                .then(if (i == 0) Modifier.focusRequester(first) else Modifier)
                                .then(if (returnPiece == null && skin.key == initialSkin && initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier)
                        )
                    }
                }
                SettingsSectionLabel(stringResource(R.string.appearance_color_theme))
                ChoiceRow(colorRow, Modifier.settingsSearchTarget(stringResource(R.string.appearance_color_theme), enabled = true), firstColorFocusRequester) { first ->
                    itemsIndexed(items = uiState.availableThemes, key = { _, theme -> theme.name }) { i, theme ->
                        ThemeSwatchChip(
                            theme = theme,
                            customColors = uiState.customThemeColors,
                            isSelected = theme == uiState.selectedTheme,
                            onClick = {
                                if (theme == AppTheme.CUSTOM) {
                                    restoreCustomThemeFocus = true
                                    showCustomThemeDialog = true
                                } else {
                                    viewModel.onEvent(ThemeSettingsEvent.SelectTheme(theme))
                                }
                            },
                            modifier = Modifier
                                .then(if (i == 0) Modifier.focusRequester(first) else Modifier)
                                .then(if (theme == AppTheme.CUSTOM) Modifier.focusRequester(customThemeFocusRequester) else Modifier)
                        )
                    }
                }
                SettingsActionRow(
                    title = stringResource(R.string.my_themes_add),
                    subtitle = null,
                    value = uiState.myThemes.size.takeIf { it > 0 }?.toString(),
                    onClick = { showMyThemes = true }
                )
            }

            val blackTitle = stringResource(R.string.look_black_background)
            LookTile(
                title = blackTitle,
                value = stringResource(uiState.blackBackground.label),
                onClick = { showBlackDialog = true },
                modifier = Modifier.fillMaxWidth().settingsSearchTarget(blackTitle, enabled = true)
            )

            SettingsSectionLabel(stringResource(R.string.look_fine_tune))
            val lines = LookPiece.shown(upright, essentialMode).chunked(if (upright) 2 else 3)
            val summaries = lookSummaries(uiState)
            val built = rememberPartsBuilt(first = 1, total = lines.size, whole = remember { scroll.value > 0 || returnPiece != null })
            lines.take(built).forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
                    line.forEach { piece ->
                        LookTile(
                            title = stringResource(piece.title),
                            value = summaries(piece),
                            onClick = { open(piece) },
                            modifier = Modifier.weight(1f)
                                .then(if (returnPiece == piece.name && initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier)
                                .onFocusChanged { if (it.isFocused && !leaving && returnPiece == piece.name) returnPiece = null }
                        )
                    }
                    repeat((if (upright) 2 else 3) - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            if (!uiState.settingsFollows) SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                SettingsActionRow(
                    title = stringResource(R.string.look_one_theme),
                    subtitle = null,
                    onClick = { viewModel.onEvent(ThemeSettingsEvent.SelectSettingsSkin(null)) }
                )
            }
        }
        SettingsVerticalScrollIndicators(state = scroll)
    }

    if (showCustomThemeDialog && AppTheme.CUSTOM in uiState.availableThemes) {
        CustomThemeDialog(
            initialColors = uiState.customThemeColors,
            allowGradient = uiState.customThemeGradientEnabled,
            onSave = { colors ->
                viewModel.onEvent(ThemeSettingsEvent.SaveCustomTheme(colors))
                showCustomThemeDialog = false
            },
            onDismiss = { showCustomThemeDialog = false }
        )
    }
    if (showMyThemes) MyThemesDialog(onDismiss = { showMyThemes = false })
    if (showBlackDialog) SettingsSingleChoiceDialog(
        title = stringResource(R.string.look_black_background),
        options = BlackBackground.entries.map { SettingsPickerOption(it, stringResource(it.label), it.about?.let { about -> stringResource(about) }) },
        selectedValue = uiState.blackBackground,
        onOptionSelected = {
            viewModel.onEvent(ThemeSettingsEvent.SelectBlackBackground(it))
            showBlackDialog = false
        },
        onDismiss = { showBlackDialog = false }
    )
}

@Composable
private fun firstOf(count: Int): FocusRequester = remember(count) { FocusRequester() }

/** Choices side by side, with arrows where there are more. */
@Composable
private fun ChoiceRow(state: LazyListState, modifier: Modifier, first: FocusRequester, content: androidx.compose.foundation.lazy.LazyListScope.(FocusRequester) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            state = state,
            modifier = modifier.fillMaxWidth().settingsOptionRow(first).settingsRowArrowRoom(state),
            contentPadding = PaddingValues(top = NuvioTheme.spacing.sm, end = NuvioTheme.spacing.sm, bottom = NuvioTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) { content(first) }
        SettingsHorizontalScrollIndicators(state = state)
    }
}

private val BlackBackground.label: Int
    get() = when (this) {
        BlackBackground.OFF -> R.string.mui7_off
        BlackBackground.PAGES -> R.string.iptv_side_menu_pages
        BlackBackground.EVERYTHING -> R.string.muisearch_everything
    }

private val BlackBackground.about: Int?
    get() = when (this) {
        BlackBackground.OFF -> null
        BlackBackground.PAGES -> R.string.appearance_amoled_mode_subtitle
        BlackBackground.EVERYTHING -> R.string.appearance_amoled_surfaces_mode_subtitle
    }

/** A theme to pick: a small Home in it, its name and a tick on the one in use. */
@Composable
private fun ThemePicture(skin: ThemeChoice, phone: Boolean, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val name = skin.shownName()
    PictureChoice(name, isSelected, onClick, modifier, Modifier.width(if (phone) 112.dp else 168.dp)) {
        SkinPreview(skin) { ThemeHome(name, Modifier.fillMaxWidth(), HomeLook(phone = phone)) }
    }
}

/** A choice shown as a [picture], with its name under it and a tick on the one in use. */
@Composable
internal fun PictureChoice(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    frame: Modifier = Modifier,
    picture: @Composable () -> Unit
) = Column(frame, verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
    var isFocused by remember { mutableStateOf(false) }
    NuvioRowCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused }.semantics {
            contentDescription = name
            role = Role.RadioButton
            selected = isSelected
        },
        shape = RoundedCornerShape(NuvioTheme.radii.xl)
    ) { picture() }
    Row(
        Modifier.clearAndSetSemantics { }.padding(horizontal = NuvioTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
    ) {
        Text(
            name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge,
            color = if (isFocused || isSelected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (isSelected) Icon(Icons.Default.Check, null, Modifier.size(NuvioTheme.spacing.lg), tint = NuvioTheme.colors.Secondary)
    }
}

/** A tile with a name and, under it, what is chosen there now. */
@Composable
private fun LookTile(title: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) = NuvioRowCard(
    onClick = onClick, modifier = modifier, shape = RoundedCornerShape(SettingsSecondaryCardRadius)
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ThemeSwatchChip(
    theme: AppTheme,
    customColors: CustomThemeColors,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val palette = remember(theme, customColors) { ThemeColors.getColorPalette(theme, customColors) }
    val label = theme.localizedName()

    NuvioRowCard(
        onClick = onClick,
        modifier = modifier
            .width(96.dp)
            .onFocusChanged { state ->
                val nowFocused = state.isFocused
                if (isFocused != nowFocused) {
                    isFocused = nowFocused
                }
            },
        shape = RoundedCornerShape(SettingsSecondaryCardRadius),
        fill = NuvioTheme.colors.Inset,
        focusFill = skinFocusFill(NuvioTheme.colors.Inset) // theme-check: ok: Classic gains the ring only
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.RadioButton
                    this.selected = isSelected
                }
                .padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.accentBrush()),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.cd_selected),
                        tint = palette.onSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(NuvioTheme.spacing.sm))

            Text(
                text = theme.localizedName(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused || isSelected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AppTheme.localizedName(): String = when (this) {
    AppTheme.CUSTOM -> stringResource(R.string.theme_color_custom)
    AppTheme.GOLD -> stringResource(R.string.theme_color_gold)
    AppTheme.JADE -> stringResource(R.string.theme_color_jade)
    AppTheme.ROSE_GOLD -> stringResource(R.string.theme_color_rose_gold)
    AppTheme.ARCTIC_BLUE -> stringResource(R.string.theme_color_arctic_blue)
    AppTheme.GRAPHITE -> stringResource(R.string.theme_color_graphite)
    AppTheme.CRIMSON -> stringResource(R.string.theme_color_crimson)
    AppTheme.OCEAN -> stringResource(R.string.theme_color_ocean)
    AppTheme.VIOLET -> stringResource(R.string.theme_color_violet)
    AppTheme.EMERALD -> stringResource(R.string.theme_color_emerald)
    AppTheme.AMBER -> stringResource(R.string.theme_color_amber)
    AppTheme.ROSE -> stringResource(R.string.theme_color_rose)
    AppTheme.WHITE -> stringResource(R.string.theme_color_white)
}
