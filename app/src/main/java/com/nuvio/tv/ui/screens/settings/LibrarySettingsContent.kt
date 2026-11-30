package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * Library settings: what a downloaded title keeps with it.
 *
 * These sit here rather than under Live TV: a download is a saved movie or series, and the
 * poster it keeps belongs to the downloads library, not to recordings.
 */
@Composable
internal fun LibrarySettingsContent(
    viewModel: LibrarySettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val firstRow = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        initialFocusRequester?.let { runCatching { it.requestFocus() } }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
    ) {
        SettingsActionRow(
            title = stringResource(R.string.iptv_settings_download_posters),
            subtitle = stringResource(
                if (settings.downloadPostersEnabled) R.string.iptv_settings_download_posters_on
                else R.string.iptv_settings_download_posters_off
            ),
            value = stringResource(
                if (settings.downloadPostersEnabled) R.string.iptv_settings_on
                else R.string.iptv_settings_off
            ),
            modifier = Modifier.focusRequester(firstRow),
            onClick = { viewModel.setDownloadPostersEnabled(!settings.downloadPostersEnabled) }
        )
        if (settings.downloadPostersEnabled) {
            SettingsActionRow(
                title = stringResource(R.string.iptv_settings_download_poster_location),
                subtitle = stringResource(
                    if (settings.downloadPosterLocation == "ALONGSIDE") R.string.iptv_settings_download_poster_alongside_note
                    else R.string.iptv_settings_download_poster_device_note
                ),
                value = stringResource(
                    if (settings.downloadPosterLocation == "ALONGSIDE") R.string.iptv_settings_download_poster_alongside
                    else R.string.iptv_settings_download_poster_device
                ),
                onClick = {
                    viewModel.setDownloadPosterLocation(
                        if (settings.downloadPosterLocation == "ALONGSIDE") "DEVICE" else "ALONGSIDE"
                    )
                }
            )
        }
    }
}
