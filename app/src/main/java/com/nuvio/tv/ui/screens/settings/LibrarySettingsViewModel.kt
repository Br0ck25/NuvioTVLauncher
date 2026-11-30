package com.nuvio.tv.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.livetv.data.LiveTvPreferences
import com.nuvio.tv.livetv.model.LiveTvSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Library settings. The two download-poster values live in the Live TV settings store because
 * that is where the download code already reads its storage choice from; this screen only shows
 * them, and nothing here is about Live TV or recordings.
 */
@HiltViewModel
class LibrarySettingsViewModel @Inject constructor(
    private val preferences: LiveTvPreferences
) : ViewModel() {

    private val _settings = MutableStateFlow(LiveTvSettings())
    val settings: StateFlow<LiveTvSettings> = _settings.asStateFlow()

    init {
        viewModelScope.launch { _settings.value = preferences.currentSettings() }
    }

    fun setDownloadPostersEnabled(enabled: Boolean) = save { it.copy(downloadPostersEnabled = enabled) }

    fun setDownloadPosterLocation(location: String) = save { it.copy(downloadPosterLocation = location) }

    private fun save(transform: (LiveTvSettings) -> LiveTvSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        viewModelScope.launch { preferences.updateSettings { transform(it) } }
    }
}
