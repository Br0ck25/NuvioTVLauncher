package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.livetv.ondemand.OnDemandFirst
import com.nuvio.tv.livetv.ondemand.OnDemandPlayerEntryPoint
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.ui.LiveTvSettingsViewModel
import com.nuvio.tv.mobile.underTop
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The "Play From On Demand First" switch. */
@Composable
private fun OnDemandFirstRow(on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current.applicationContext
    SettingsToggleRow(stringResource(R.string.on_demand_first), stringResource(R.string.on_demand_first_sub), on, {
        onChange(!on)
        if (!on) CoroutineScope(Dispatchers.IO).launch { // Finishes also when the page is left at once
            runCatching {
                OnDemandFirst.letPlayPick(EntryPointAccessors.fromApplication(context, OnDemandPlayerEntryPoint::class.java).playerSettingsDataStore())
            }
        }
    }, modifier = modifier)
}

/** The provider's movies and shows as a source: Play first, in the list, their tab's place and Auto-Play. */
@Composable
internal fun OnDemandSourceRows(s: LiveTvSettings, update: ((LiveTvSettings) -> LiveTvSettings) -> Unit, firstRow: Modifier = Modifier) {
    val context = LocalContext.current
    var pickingPosition by remember { mutableStateOf(false) }
    OnDemandFirstRow(s.onDemandFirst, firstRow) { on -> update { it.copy(onDemandFirst = on) } }
    if (!s.onDemandFirst) { // It stands for these three
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_on_demand_in_streams),
            stringResource(R.string.iptv_settings_your_provider_s_copy_offered_with_your_addon),
            s.onDemandInStreams,
            { update { it.copy(onDemandInStreams = !it.onDemandInStreams) } }
        )
        SettingsActionRow(
            title = stringResource(R.string.iptv_settings_on_demand_tab_position),
            subtitle = stringResource(R.string.iptv_settings_where_its_tab_goes_in_the_stream_list),
            value = streamsPositionLabel(context, s.onDemandStreamsPosition),
            onClick = { pickingPosition = true }
        )
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_let_auto_play_pick_on_demand),
            stringResource(R.string.iptv_settings_only_when_its_tab_is_first_and_auto),
            s.onDemandAutoPlay,
            { update { it.copy(onDemandAutoPlay = !it.onDemandAutoPlay) } }
        )
    }
    if (pickingPosition) SettingsSingleChoiceDialog(
        title = stringResource(R.string.iptv_settings_on_demand_tab_position_2),
        options = listOf("FIRST", "AFTER_FIRST", "LAST").map { SettingsPickerOption(it, streamsPositionLabel(context, it)) },
        selectedValue = s.onDemandStreamsPosition,
        onOptionSelected = { v -> update { it.copy(onDemandStreamsPosition = v) }; pickingPosition = false },
        onDismiss = { pickingPosition = false }
    )
}

/** Settings > Content & Add-ons > On Demand: the same settings as Live TV's Search & Streams, beside the other sources. */
@Composable
internal fun OnDemandSourceSettingsContent(initialFocusRequester: FocusRequester, viewModel: LiveTvSettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().settingsArrowRoom(scroll).verticalScroll(scroll).padding(underTop(scroll)),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsDetailHeader(stringResource(R.string.on_demand_source_title), stringResource(R.string.on_demand_source_subtitle))
        SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
            OnDemandSourceRows(settings, viewModel::update, Modifier.focusRequester(initialFocusRequester))
        }
    }
}
