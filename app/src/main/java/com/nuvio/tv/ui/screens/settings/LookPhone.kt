package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R

/** On a phone or tablet: its theme is the TV's, or one of its own. */
@Composable
internal fun SameAsTvRow(state: ThemeSettingsUiState, onEvent: (ThemeSettingsEvent) -> Unit) = SettingsToggleRow(
    title = stringResource(R.string.look_same_as_tv),
    subtitle = stringResource(R.string.look_same_as_tv_sub),
    checked = state.phoneSameAsTv,
    onToggle = { onEvent(ThemeSettingsEvent.SetPhoneSameAsTv(!state.phoneSameAsTv)) }
)
