package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.core.debrid.DirectDebridStreamFilter
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.player.StreamAutoPlaySelector
import com.nuvio.tv.data.local.PlayerSettingsDataStore
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.domain.model.DebridStreamPreferences
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.repository.StreamRepository
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Search before Play (from Nuvio Arc): the details page starts the source search for what Play would play, so
 * the sources (and Best quality's pick) are ready when Play is pressed. The search is the shared one the stream
 * screen joins, so nothing is searched twice. Off in settings for addons that grab content when searched.
 * Returns Arc's source line for the page: the source auto-play will pick, shown under the title.
 */
@Composable
internal fun SearchBeforePlay(type: String, videoId: String, season: Int?, episode: Int?): State<SourceLine?> {
    val viewModel: SearchBeforePlayViewModel = hiltViewModel()
    LaunchedEffect(type, videoId, season, episode) {
        viewModel.search(type, videoId, season, episode)
    }
    return viewModel.line.collectAsState()
}

/** The line under the title: still searching, or the source auto-play will pick (its details joined by " · "). */
internal data class SourceLine(val searching: Boolean, val text: String = "")

/** Arc's source line: a spinner while searching, then a tick and the picked source. */
@Composable
internal fun SourceLineRow(line: SourceLine) {
    Row(Modifier.fillMaxWidth(0.6f), verticalAlignment = Alignment.CenterVertically) {
        if (line.searching) {
            CircularProgressIndicator(Modifier.size(14.dp), color = Color.White.copy(alpha = 0.7f), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NuvioTheme.colors.FocusRing, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (line.searching) "Finding the best source…" else line.text,
            color = Color.White.copy(alpha = if (line.searching) 0.6f else 0.85f),
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    Spacer(Modifier.height(14.dp))
}

@HiltViewModel
class SearchBeforePlayViewModel @Inject constructor(
    private val streamRepository: StreamRepository,
    private val playerSettingsDataStore: PlayerSettingsDataStore
) : ViewModel() {
    private var job: Job? = null
    private val _line = MutableStateFlow<SourceLine?>(null)
    internal val line: StateFlow<SourceLine?> = _line

    fun search(type: String, videoId: String, season: Int?, episode: Int?) {
        job?.cancel()
        _line.value = null
        job = viewModelScope.launch {
            delay(SETTLE_MS) // A details page opened in passing (or a season being browsed) searches nothing.
            val settings = playerSettingsDataStore.playerSettings.first()
            if (!settings.searchSourcesBeforePlay) return@launch
            // The line shows auto-play's pick, so only when auto-play makes one.
            val showLine = settings.streamAutoPlayMode != StreamAutoPlayMode.MANUAL
            if (showLine) _line.value = SourceLine(searching = true)
            var pick: Stream? = null
            // Collecting starts the shared search; it keeps running after this page closes, so Play joins it.
            runCatching {
                streamRepository.getStreamsFromAllAddons(type = type, videoId = videoId, season = season, episode = episode)
                    .collect { result ->
                        if (!showLine || result !is NetworkResult.Success) return@collect
                        val groups = result.data
                        pick = StreamAutoPlaySelector.selectAutoPlayStream(
                            streams = groups.flatMap { it.streams },
                            mode = settings.streamAutoPlayMode,
                            regexPattern = settings.streamAutoPlayRegex,
                            source = settings.streamAutoPlaySource,
                            installedAddonNames = groups.map { it.addonName }.toSet(),
                            selectedAddons = settings.streamAutoPlaySelectedAddons,
                            selectedPlugins = settings.streamAutoPlaySelectedPlugins,
                            qualityRules = settings.streamQualityRules,
                            lowQualityGroups = settings.streamLowQualityGroups
                        )
                    }
            }
            if (showLine) _line.value = pick?.let { SourceLine(searching = false, text = describe(it, settings.streamQualityRules)) }
        }
    }

    /** "2160p · HDR10 · HEVC · 18.2 GB · Torrentio": from the same parsing Best quality ranks with. */
    private fun describe(stream: Stream, rules: DebridStreamPreferences): String {
        val facts = runCatching { DirectDebridStreamFilter.factsFor(stream, rules) }.getOrNull()
        return buildList {
            facts?.resolution?.label?.takeIf { it != "Unknown" }?.let(::add)
            facts?.visualTags?.firstOrNull()?.label?.takeIf { it != "Unknown" && it != "SDR" }?.let(::add)
            facts?.encode?.label?.takeIf { it != "Unknown" }?.let(::add)
            facts?.size?.takeIf { it > 0 }?.let { add("%.1f GB".format(it / 1_000_000_000.0)) }
            stream.addonName.takeIf { it.isNotBlank() }?.let(::add)
        }.joinToString(" · ")
    }

    private companion object {
        const val SETTLE_MS = 800L
    }
}
