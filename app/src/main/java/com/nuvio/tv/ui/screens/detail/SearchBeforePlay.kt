package com.nuvio.tv.ui.screens.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.local.PlayerSettingsDataStore
import com.nuvio.tv.domain.repository.StreamRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Search before Play (from Nuvio Arc): the details page starts the source search for what Play would play, so
 * the sources (and Best quality's pick) are ready when Play is pressed. The search is the shared one the stream
 * screen joins, so nothing is searched twice. Off in settings for addons that grab content when searched.
 */
@Composable
internal fun SearchBeforePlay(type: String, videoId: String, season: Int?, episode: Int?) {
    val viewModel: SearchBeforePlayViewModel = hiltViewModel()
    LaunchedEffect(type, videoId, season, episode) {
        viewModel.search(type, videoId, season, episode)
    }
}

@HiltViewModel
class SearchBeforePlayViewModel @Inject constructor(
    private val streamRepository: StreamRepository,
    private val playerSettingsDataStore: PlayerSettingsDataStore
) : ViewModel() {
    private var job: Job? = null

    fun search(type: String, videoId: String, season: Int?, episode: Int?) {
        job?.cancel()
        job = viewModelScope.launch {
            delay(SETTLE_MS) // A details page opened in passing (or a season being browsed) searches nothing.
            if (!playerSettingsDataStore.playerSettings.first().searchSourcesBeforePlay) return@launch
            // Collecting starts the shared search; it keeps running after this page closes, so Play joins it.
            runCatching {
                streamRepository.getStreamsFromAllAddons(type = type, videoId = videoId, season = season, episode = episode)
                    .collect {}
            }
        }
    }

    private companion object {
        const val SETTLE_MS = 800L
    }
}
