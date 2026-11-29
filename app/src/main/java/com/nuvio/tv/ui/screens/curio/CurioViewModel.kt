package com.nuvio.tv.ui.screens.curio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.curio.CurioDeck
import com.nuvio.tv.core.curio.CurioDeckBuilder
import com.nuvio.tv.core.curio.CurioKind
import com.nuvio.tv.core.curio.CurioMood
import com.nuvio.tv.core.curio.CurioReaction
import com.nuvio.tv.core.curio.CurioStore
import com.nuvio.tv.core.curio.curioGenreStrip
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.WatchProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject

/** What the Curio page is showing right now. */
data class CurioUiState(
    val loading: Boolean = true,
    val deck: CurioDeck = CurioDeck(),
    /** Genres worth filtering by, from this profile's own history. */
    val genres: List<String> = emptyList(),
    val kind: CurioKind? = null,
    val genre: String? = null,
    val mood: CurioMood = CurioMood.ForYou,
    val emptyReason: EmptyReason? = null,
) {
    enum class EmptyReason { NO_HISTORY, NO_MATCHES }

    /** The rows the page draws; the type filter is applied here, at draw time. */
    val rows get() = deck.rowsFor(kind)
}

/**
 * The Curio page.
 *
 * The deck is computed here rather than shared with Home, so changing a mood does not push work
 * back into Home's state. The engine is pure and cheap, and both read the same already-loaded
 * catalogs.
 */
@HiltViewModel
class CurioViewModel @Inject constructor(
    private val store: CurioStore,
    private val watchProgressRepository: com.nuvio.tv.domain.repository.WatchProgressRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CurioUiState())
    val uiState: StateFlow<CurioUiState> = _uiState.asStateFlow()

    private var catalogRows: List<CatalogRow> = emptyList()
    private var history: List<WatchProgress> = emptyList()
    private var watchedKeys: Set<String> = emptySet()
    private var inProgressKeys: Set<String> = emptySet()

    init {
        // The stored mood is the one the page opens on; it survives between visits, unlike type.
        viewModelScope.launch {
            store.mood.collect { mood ->
                _uiState.value = _uiState.value.copy(mood = mood)
            }
        }
    }

    /**
     * Collects this profile's history, so the page works from real watch data.
     *
     * Watched and in-progress keys are kept apart from the history because the deck builder needs
     * to exclude them: something already watched is never a suggestion.
     */
    fun start() {
        viewModelScope.launch {
            val watchedMovies = runCatching { watchProgressRepository.observeWatchedMovieIds().first() }
                .getOrDefault(emptySet())
            val seeds = runCatching { watchProgressRepository.observeNextUpSeeds().first() }
                .getOrDefault(emptyList())
            val episodes = runCatching { watchProgressRepository.getWatchedShowEpisodes() }
                .getOrDefault(emptyMap())

            watchedKeys = watchedMovies.mapTo(HashSet()) { "movie:${it.trim().lowercase()}" } +
                episodes.keys.mapTo(HashSet()) { "series:${it.trim().lowercase()}" }
            inProgressKeys = seeds
                .filter { it.isInProgress() }
                .mapTo(HashSet()) {
                    val kind = if (it.season != null) "series" else "movie"
                    "$kind:${it.contentId.trim().lowercase()}"
                }
            history = seeds
            rebuild()
        }
    }

    /** Called by the screen with the catalogs Home already loaded, so nothing new is fetched. */
    fun supplyCatalogs(rows: List<CatalogRow>) {
        catalogRows = rows
        rebuild()
    }

    fun setKind(kind: CurioKind?) {
        _uiState.value = _uiState.value.copy(kind = kind)
    }

    fun setGenre(genre: String?) {
        if (_uiState.value.genre == genre) return
        _uiState.value = _uiState.value.copy(genre = genre)
        rebuild()
    }

    fun setMood(mood: CurioMood) {
        if (_uiState.value.mood == mood) return
        _uiState.value = _uiState.value.copy(mood = mood)
        viewModelScope.launch { store.setMood(mood) }
        rebuild()
    }

    /** Records an opinion and rebuilds, so the shelf follows immediately. */
    fun react(key: String, reaction: CurioReaction) {
        viewModelScope.launch {
            store.react(key, reaction)
            rebuild()
        }
    }

    /**
     * Builds the deck for the current filters.
     *
     * Runs on a background dispatcher: ranking a few thousand catalog entries is quick but not
     * free, and this is exactly the work that makes a Fire Stick stutter on the UI thread.
     */
    private fun rebuild() {
        val rows = catalogRows
        val history = history
        if (rows.isEmpty() || history.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                loading = false,
                deck = CurioDeck(),
                genres = emptyList(),
                emptyReason = if (history.isEmpty()) CurioUiState.EmptyReason.NO_HISTORY
                else CurioUiState.EmptyReason.NO_MATCHES,
            )
            return
        }
        val watched = watchedKeys
        val inProgress = inProgressKeys
        val state = _uiState.value
        viewModelScope.launch {
            val built = withContext(Dispatchers.Default) {
                val reactions = store.state.value.reactions()
                CurioDeckBuilder.build(
                    catalogRows = rows,
                    history = history,
                    watchedKeys = watched,
                    inProgressKeys = inProgress,
                    reactions = reactions,
                    dismissed = reactions.hidden,
                    mood = state.mood,
                    rotationSeed = CurioDeckBuilder.rotationSeed(),
                    nowYear = Calendar.getInstance().get(Calendar.YEAR),
                    genre = state.genre,
                )
            }
            // The strip comes from the same seeds the deck was built from, so it only ever offers
            // genres this profile actually watches.
            val genres = withContext(Dispatchers.Default) {
                curioGenreStrip(
                    com.nuvio.tv.core.curio.CurioSeeds.build(
                        history = history,
                        reactions = store.state.value.reactions(),
                        dismissed = store.state.value.reactions().hidden,
                    ).map { seed ->
                        val match = rows.asSequence()
                            .flatMap { it.items.asSequence() }
                            .firstOrNull { it.id.equals(seed.id, ignoreCase = true) }
                        if (match == null) seed
                        else seed.copy(
                            genres = match.genres.mapTo(linkedSetOf()) {
                                com.nuvio.tv.core.curio.normalize(it)
                            }
                        )
                    }.filter { it.genres.isNotEmpty() }
                )
            }
            _uiState.value = _uiState.value.copy(
                loading = false,
                deck = built,
                genres = genres,
                emptyReason = if (built.isEmpty) CurioUiState.EmptyReason.NO_MATCHES else null,
            )
        }
    }
}
