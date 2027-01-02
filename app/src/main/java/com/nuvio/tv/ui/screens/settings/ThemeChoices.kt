package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.BlackBackground
import com.nuvio.tv.domain.model.ThemeChoice
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.SkinPreview
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import kotlinx.coroutines.launch

/**
 * The themes as pictures (of a [phone] where that is held) and the accent colors, with [look]'s ticked.
 * [inUse] lands on the theme in use, and [onShown] runs once the rows stand on it.
 */
@Composable
internal fun ThemeChoices(
    state: ThemeSettingsUiState,
    look: LookChoice,
    phone: Boolean,
    onEvent: (ThemeSettingsEvent) -> Unit,
    inUse: FocusRequester? = null,
    onShown: suspend () -> Unit = {}
) {
    var showCustom by remember(state.customThemeGradientEnabled) { mutableStateOf(false) }
    var restoreCustom by remember { mutableStateOf(false) }
    val firstColor = remember { FocusRequester() }
    val customColor = remember { FocusRequester() }
    LaunchedEffect(showCustom, state.availableThemes) {
        if (AppTheme.CUSTOM !in state.availableThemes) {
            val wasEditing = showCustom
            showCustom = false
            restoreCustom = false
            if (wasEditing) firstColor.requestFocusAfterFrames()
        } else if (!showCustom && restoreCustom) {
            restoreCustom = false
            customColor.requestFocusAfterFrames()
        }
    }

    val skinRow = rememberLazyListState()
    val colorRow = rememberLazyListState()
    // The themes in use as the page opens: scrolled to, and the theme's picture is where focus lands.
    var initialSkin by remember { mutableStateOf<String?>(null) }
    val skins: List<ThemeChoice> = AppSkin.entries + state.myThemes
    val peek = with(LocalDensity.current) { NuvioTheme.spacing.xxl.roundToPx() } // Clear of the row's faded edge
    LaunchedEffect(state.themesLoaded) {
        if (!state.themesLoaded || initialSkin != null) return@LaunchedEffect
        initialSkin = look.skin.key
        colorRow.scrollToItem(state.availableThemes.indexOf(look.accent).coerceAtLeast(0), -peek)
        skinRow.scrollToItem(skins.indexOfFirst { it.key == initialSkin }.coerceAtLeast(0), -peek)
        onShown()
    }

    // On a phone: one picture big enough to see what differs, and the themes small under it
    if (phone) SkinPreview(look.skin) { ThemeWindow(Modifier.widthIn(max = 440.dp).fillMaxWidth()) }
    ChoiceRow(skinRow, Modifier.settingsSearchTarget(stringResource(R.string.appearance_launcher_theme), enabled = true), skins.indexOfFirst { it.key == look.skin.key }.coerceAtLeast(0), firstOf(skins.size)) { first ->
        items(skins, key = { it.key }) { skin ->
            ThemePicture(
                skin = skin,
                frame = if (phone) Modifier.width(88.dp) else Modifier.fillParentMaxWidth(THIRD_OF_ROW).widthIn(min = 192.dp),
                small = phone,
                isSelected = skin.key == look.skin.key,
                onClick = { onEvent(ThemeSettingsEvent.SelectLauncherSkin(skin)) },
                modifier = Modifier
                    .then(if (skin.key == look.skin.key) Modifier.focusRequester(first) else Modifier)
                    .then(if (skin.key == initialSkin && inUse != null) Modifier.focusRequester(inUse) else Modifier)
            )
        }
    }
    look.skin.about?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary) }
    SettingsSectionLabel(stringResource(R.string.appearance_color_theme))
    ChoiceRow(colorRow, Modifier.settingsSearchTarget(stringResource(R.string.appearance_color_theme), enabled = true), state.availableThemes.indexOf(look.accent).coerceAtLeast(0), firstColor) { first ->
        items(state.availableThemes, key = { it.name }) { theme ->
            ThemeSwatchChip(
                theme = theme,
                customColors = look.customColors,
                isSelected = theme == look.accent,
                onClick = {
                    if (theme == AppTheme.CUSTOM) {
                        restoreCustom = true
                        showCustom = true
                    } else {
                        onEvent(ThemeSettingsEvent.SelectTheme(theme))
                    }
                },
                modifier = Modifier
                    .then(if (theme == look.accent) Modifier.focusRequester(first) else Modifier)
                    .then(if (theme == AppTheme.CUSTOM) Modifier.focusRequester(customColor) else Modifier)
            )
        }
    }

    if (showCustom && AppTheme.CUSTOM in state.availableThemes) CustomThemeDialog(
        initialColors = look.customColors,
        allowGradient = state.customThemeGradientEnabled,
        onSave = { colors ->
            onEvent(ThemeSettingsEvent.SaveCustomTheme(colors))
            showCustom = false
        },
        onDismiss = { showCustom = false }
    )
}

/** Add or Make a Theme, with how many were ([count]). */
@Composable
internal fun AddThemeRow(count: Int) {
    var showMyThemes by remember { mutableStateOf(false) }
    SettingsActionRow(
        title = stringResource(R.string.my_themes_add),
        subtitle = null,
        value = count.takeIf { it > 0 }?.toString(),
        onClick = { showMyThemes = true }
    )
    if (showMyThemes) MyThemesDialog(onDismiss = { showMyThemes = false })
}

/** Off, Pages or Everything. */
@Composable
internal fun BlackBackgroundDialog(selected: BlackBackground, onSelected: (BlackBackground) -> Unit, onDismiss: () -> Unit) = SettingsSingleChoiceDialog(
    title = stringResource(R.string.look_black_background),
    subtitle = stringResource(R.string.look_black_about),
    options = BlackBackground.entries.map { SettingsPickerOption(it, stringResource(it.label), it.about?.let { about -> stringResource(about) }) },
    selectedValue = selected,
    onOptionSelected = {
        onSelected(it)
        onDismiss()
    },
    onDismiss = onDismiss
)

@Composable
private fun firstOf(count: Int): FocusRequester = remember(count) { FocusRequester() }

/** Choices side by side, with arrows where there are more. Up and Down land on the [chosen]th, the one in use. */
@Composable
private fun ChoiceRow(state: LazyListState, modifier: Modifier, chosen: Int, first: FocusRequester, content: LazyListScope.(FocusRequester) -> Unit) {
    val scope = rememberCoroutineScope()
    val peek = with(LocalDensity.current) { NuvioTheme.spacing.xxl.roundToPx() } // Clear of the row's faded edge
    val landing = Modifier.focusProperties {
        onEnter = {
            if (requestedFocusDirection == FocusDirection.Up || requestedFocusDirection == FocusDirection.Down) {
                cancelFocusChange()
                scope.launch {
                    val seen = state.layoutInfo.run { visibleItemsInfo.any { it.index == chosen && it.offset >= 0 && it.offset + it.size <= viewportEndOffset } }
                    if (!seen) state.scrollToItem(chosen, -peek)
                    first.requestFocusAfterFrames()
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            state = state,
            modifier = modifier.fillMaxWidth().then(landing).focusGroup().settingsRowArrowRoom(state),
            contentPadding = PaddingValues(top = NuvioTheme.spacing.sm, end = NuvioTheme.spacing.sm, bottom = NuvioTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) { content(first) }
        SettingsHorizontalScrollIndicators(state = state)
    }
}

internal val BlackBackground.label: Int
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

/** What sets a theme of ours apart, in a few words. */
private val ThemeChoice.about: Int?
    get() = when (this) {
        AppSkin.CLASSIC -> R.string.look_about_classic
        AppSkin.GLASS -> R.string.look_about_glass
        AppSkin.MATERIAL -> R.string.look_about_material
        else -> null
    }

/** A theme to pick: what it changes, drawn in it, its name and a tick on the one in use. */
@Composable
private fun ThemePicture(skin: ThemeChoice, frame: Modifier, small: Boolean, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val name = skin.shownName()
    PictureChoice(name, isSelected, onClick, modifier, frame) {
        SkinPreview(skin) { if (small) ThemeThumb(Modifier.fillMaxWidth()) else ThemeCloseUp(Modifier.fillMaxWidth()) }
    }
}

/** Three themes side by side, with the room between them. */
private const val THIRD_OF_ROW = 0.315f
