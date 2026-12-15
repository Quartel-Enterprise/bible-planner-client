package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesCompletedBadge
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesTile
import com.quare.bibleplanner.android.designsystem.episode.episodeProgressLabel
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private const val FULL_PERCENT = 100f
private const val COMING_SOON_ALPHA = 0.5f
private val thumbnailWidth = 96.dp

// Why: the card of the book's series of episodes, between its synopsis and its chapters.
@Composable
internal fun BookDetailsEpisodesSection(
    state: BookEpisodesSectionUiState.Loaded,
    onEvent: (BookEpisodesSectionUiEvent) -> Unit,
) {
    Card(
        onClick = { onEvent(BookEpisodesSectionUiEvent.OnCardClick) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EpisodeSeriesTile(
                    imageUrl = state.coverUrl,
                    modifier = Modifier.width(thumbnailWidth),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.book_details_episodes_series,
                            state.episodeCount,
                            state.episodeCount,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = episodeProgressLabel(
                            listenedCount = state.listenedCount,
                            episodeCount = state.episodeCount,
                            percent = state.percent,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.isCompleted) EpisodeSeriesCompletedBadge()
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { state.percent / FULL_PERCENT },
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
            )
            state.continueAction?.let { continueAction ->
                FilledTonalButton(
                    onClick = { onEvent(BookEpisodesSectionUiEvent.OnContinueClick) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(text = continueAction.toLabel())
                }
            }
        }
    }
}

// Why: a book whose series isn't published yet says so where its series will be, with nothing to open.
@Composable
internal fun BookDetailsEpisodesComingSoonCard() {
    Card(
        // Why: with nothing to open, the card is read as one item, as the coming-soon row of the Episodes tab.
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EpisodeSeriesTile(
                imageUrl = null,
                modifier = Modifier
                    .width(thumbnailWidth)
                    .alpha(COMING_SOON_ALPHA),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(DesignSystemR.string.episode_series_coming_soon),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(DesignSystemR.string.episode_series_coming_soon_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SeriesContinueUiModel.toLabel(): String = when (kind) {
    ContinueEpisodeKind.CONTINUE -> stringResource(
        DesignSystemR.string.episode_continue,
        episodeNumber,
    )

    ContinueEpisodeKind.START -> stringResource(
        DesignSystemR.string.episode_start,
        episodeNumber,
    )

    ContinueEpisodeKind.LISTEN_AGAIN -> stringResource(DesignSystemR.string.episode_listen_again)
}
