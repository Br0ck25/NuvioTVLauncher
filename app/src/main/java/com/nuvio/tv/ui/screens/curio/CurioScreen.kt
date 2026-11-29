package com.nuvio.tv.ui.screens.curio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.core.curio.CurioKind
import com.nuvio.tv.core.curio.CurioMood
import com.nuvio.tv.core.curio.CurioRow
import com.nuvio.tv.ui.components.ContentCard
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizedGenreLabel

/**
 * Curio: what to watch, worked out from what you have already watched.
 *
 * The page is organised as tastes rather than filters, because that is the thing it can do that a
 * catalogue cannot: it knows that your slow science fiction and your comfort comedies are separate
 * things, and gives each its own named row.
 */
@Composable
fun CurioScreen(
    onOpenDetail: (id: String, type: String) -> Unit,
    onClose: () -> Unit,
    viewModel: CurioViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val closeFocus = remember { FocusRequester() }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.start()
        androidx.compose.runtime.withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = NuvioTheme.spacing.xxxl, end = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.curio_title),
                        color = NuvioTheme.colors.TextPrimary,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.curio_subtitle),
                        color = NuvioTheme.colors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Spacer(Modifier.height(NuvioTheme.spacing.lg))

            // Type first, then genre, then mood: Down walks through them in the order they matter.
            Strip {
                Chip(
                    label = stringResource(R.string.curio_kind_all),
                    selected = state.kind == null,
                    onSelect = { viewModel.setKind(null) },
                    focusRequester = closeFocus,
                )
                Chip(
                    label = stringResource(R.string.curio_kind_movies),
                    selected = state.kind == CurioKind.Movie,
                    onSelect = { viewModel.setKind(CurioKind.Movie) },
                )
                Chip(
                    label = stringResource(R.string.curio_kind_series),
                    selected = state.kind == CurioKind.Series,
                    onSelect = { viewModel.setKind(CurioKind.Series) },
                )
            }

            if (state.genres.isNotEmpty()) {
                Spacer(Modifier.height(NuvioTheme.spacing.sm))
                Strip {
                    Chip(
                        label = stringResource(R.string.curio_genre_any),
                        selected = state.genre == null,
                        onSelect = { viewModel.setGenre(null) },
                    )
                    state.genres.forEach { genre ->
                        Chip(
                            label = localizedGenreLabel(genre),
                            selected = state.genre == genre,
                            onSelect = { viewModel.setGenre(genre) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(NuvioTheme.spacing.sm))
            Strip {
                CurioMood.entries.forEach { mood ->
                    Chip(
                        label = moodLabel(mood),
                        selected = state.mood == mood,
                        onSelect = { viewModel.setMood(mood) },
                    )
                }
            }

            Spacer(Modifier.height(NuvioTheme.spacing.lg))

            when {
                state.emptyReason == CurioUiState.EmptyReason.NO_HISTORY ->
                    Message(stringResource(R.string.curio_empty_no_history))
                state.emptyReason == CurioUiState.EmptyReason.NO_MATCHES ->
                    Message(stringResource(R.string.curio_empty_no_matches))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = NuvioTheme.spacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xl),
                ) {
                    items(state.rows, key = { row -> row.taste?.name ?: "row" }) { row ->
                        TasteRow(row = row, onOpenDetail = onOpenDetail)
                    }
                }
            }
        }
    }
}

/**
 * One taste, named after what its seeds share, with the seeds it came from stated plainly.
 *
 * Naming the films is the trust mechanism: a percentage is a claim someone can dispute, but
 * "from Arrival and Interstellar" is evidence.
 */
@Composable
private fun TasteRow(
    row: CurioRow,
    onOpenDetail: (id: String, type: String) -> Unit,
) {
    val taste = row.taste ?: return
    val seedNames = taste.seeds.map { it.name }

    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = NuvioTheme.spacing.xxxl, end = NuvioTheme.spacing.xxl)) {
            Text(
                text = taste.name.uppercase(),
                color = NuvioTheme.colors.TextPrimary,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.curio_row_from, seedNames.first()) +
                    if (seedNames.size > 1) {
                        " " + stringResource(R.string.curio_row_and_more, seedNames.size - 1)
                    } else "",
                color = NuvioTheme.colors.TextSecondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(NuvioTheme.spacing.sm))
        LazyRow(
            contentPadding = PaddingValues(horizontal = NuvioTheme.spacing.xxxl),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
        ) {
            items(row.picks, key = { it.item.id }) { pick ->
                ContentCard(
                    item = pick.item,
                    onClick = { onOpenDetail(pick.item.id, pick.item.apiType) },
                )
            }
        }
    }
}

@Composable
private fun Strip(content: @Composable () -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = NuvioTheme.spacing.xxxl),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
    ) {
        item { Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) { content() } }
    }
}

@Composable
private fun Chip(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    androidx.tv.material3.Button(
        onClick = onSelect,
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
        colors = androidx.tv.material3.ButtonDefaults.colors(
            containerColor = if (selected) NuvioTheme.colors.Primary else NuvioTheme.colors.Surface,
            contentColor = if (selected) NuvioTheme.colors.Background else NuvioTheme.colors.TextPrimary,
        ),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = NuvioTheme.colors.TextSecondary,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun moodLabel(mood: CurioMood): String = stringResource(
    when (mood) {
        CurioMood.ForYou -> R.string.curio_mood_for_you
        CurioMood.Lighter -> R.string.curio_mood_lighter
        CurioMood.Darker -> R.string.curio_mood_darker
        CurioMood.Newer -> R.string.curio_mood_newer
        CurioMood.Older -> R.string.curio_mood_older
        CurioMood.HiddenGems -> R.string.curio_mood_hidden_gems
        CurioMood.Family -> R.string.curio_mood_family
        CurioMood.International -> R.string.curio_mood_international
        CurioMood.Quick -> R.string.curio_mood_quick
    }
)
