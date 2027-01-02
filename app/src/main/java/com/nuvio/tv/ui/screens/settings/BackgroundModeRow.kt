package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.BackgroundMode

/** How a page's artwork colours what is behind it: Home and title pages each have their own. */
@Composable
internal fun BackgroundModeRow(
    mode: BackgroundMode,
    onModeSelected: (BackgroundMode) -> Unit
) {
    val options = listOf(
        SettingsPickerOption(
            BackgroundMode.NORMAL,
            stringResource(R.string.layout_background_mode_normal),
            stringResource(R.string.layout_background_mode_normal_desc)
        ),
        SettingsPickerOption(
            BackgroundMode.CINEMATIC,
            stringResource(R.string.layout_background_mode_cinematic),
            stringResource(R.string.layout_background_mode_cinematic_desc)
        ),
        SettingsPickerOption(
            BackgroundMode.DOMINANT_COLOR,
            stringResource(R.string.layout_background_mode_dominant_color),
            stringResource(R.string.layout_background_mode_dominant_color_desc)
        )
    )

    PageChoice(
        label = stringResource(R.string.layout_background_mode),
        description = options.first { it.value == mode }.description,
        options = options,
        selected = options.first { it.value == mode },
        optionLabel = { it.title },
        onSelect = { onModeSelected(it.value) }
    )
}
