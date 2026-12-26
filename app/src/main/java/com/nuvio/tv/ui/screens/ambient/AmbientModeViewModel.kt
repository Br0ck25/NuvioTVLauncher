package com.nuvio.tv.ui.screens.ambient

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.local.AmbientModeDataStore
import com.nuvio.tv.domain.model.AmbientArtworkSources
import com.nuvio.tv.domain.model.AmbientModeSettings
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PRELOAD_DELAY_MS = 20_000L
private const val REFRESH_INTERVAL_MS = 30L * 60_000L

data class AmbientProfileSlides(val profileId: Int?, val items: List<AmbientSlide> = emptyList())

private data class ArtworkKey(
    val profileId: Int,
    val catalogKeys: List<String>,
    val sources: AmbientArtworkSources
)

@HiltViewModel
class AmbientModeViewModel @Inject constructor(
    dataStore: AmbientModeDataStore,
    private val loader: AmbientSlideLoader,
    private val profileManager: ProfileManager
) : ViewModel() {

    val profileId = profileManager.activeProfileId

    private val scopedSettings = combine(profileId, dataStore.profileSettings) { id, (owner, settings) ->
        if (id == owner) id to settings else null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AmbientModeSettings> = scopedSettings
        .map { it?.second ?: AmbientModeSettings(enabled = false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AmbientModeSettings(enabled = false))

    private val _slides = MutableStateFlow(AmbientProfileSlides(null))
    val slides: StateFlow<AmbientProfileSlides> = _slides.asStateFlow()

    private var loadJob: Job? = null
    private var loadingKey: ArtworkKey? = null
    private var loadedKey: ArtworkKey? = null
    private var loadedAt = 0L

    init {
        viewModelScope.launch {
            scopedSettings.map { scoped ->
                scoped?.takeIf { it.second.enabled }?.let { (id, settings) ->
                    ArtworkKey(id, settings.catalogKeys, settings.artwork)
                }
            }.distinctUntilChanged().collectLatest { key ->
                if (key != loadedKey || key == null) {
                    loadJob?.cancel()
                    loadingKey = null
                    loadedKey = null
                    _slides.value = AmbientProfileSlides(key?.profileId)
                }
                if (key != null) {
                    delay(PRELOAD_DELAY_MS)
                    val current = scopedSettings.value ?: return@collectLatest
                    if (key != loadedKey) refresh(key, current.second)
                }
            }
        }
    }

    fun onShown(homeContinueWatching: () -> List<ContinueWatchingItem>?) {
        val (id, current) = scopedSettings.value ?: return
        if (!current.enabled || id != profileId.value) return
        val key = ArtworkKey(id, current.catalogKeys, current.artwork)
        val stale = SystemClock.elapsedRealtime() - loadedAt > REFRESH_INTERVAL_MS
        if (key != loadedKey || stale || _slides.value.items.isEmpty() || key.sources.hasPersonalSources) {
            val homeItems = if (key.sources.continueWatchingCount > 0) homeContinueWatching() else null
            refresh(key, current, homeItems, force = key.sources.hasPersonalSources)
        } else {
            _slides.value = _slides.value.copy(items = _slides.value.items.shuffled())
        }
    }

    private fun refresh(
        key: ArtworkKey,
        settings: AmbientModeSettings,
        homeItems: List<ContinueWatchingItem>? = null,
        force: Boolean = false
    ) {
        if (key.profileId != profileId.value) return
        if (!force && loadJob?.isActive == true && loadingKey == key) return
        loadJob?.cancel()
        loadingKey = key
        loadJob = viewModelScope.launch {
            val result = try {
                loader.load(settings, homeItems)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            val current = scopedSettings.value
            if (current == null || !current.second.enabled || key.profileId != profileId.value ||
                key != ArtworkKey(current.first, current.second.catalogKeys, current.second.artwork)) return@launch
            // Personal sources may now be empty (e.g. a finished show); do not keep old personal artwork.
            if (result.isNotEmpty() || key != loadedKey || key.sources.hasPersonalSources) {
                _slides.value = AmbientProfileSlides(key.profileId, result)
            }
            loadedKey = key
            loadedAt = SystemClock.elapsedRealtime()
        }
    }
}
