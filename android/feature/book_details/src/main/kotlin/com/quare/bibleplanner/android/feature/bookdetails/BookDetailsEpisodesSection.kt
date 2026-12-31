package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesCompletedBadge
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesTile
import com.quare.bibleplanner.android.designsystem.episode.continueEpisodeLabel
import com.quare.bibleplanner.android.designsystem.episode.episodeProgressLabel
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private const val FULL_PERCENT = 100f
private const val COMING_SOON_ALPHA = 0.5f
private val thumbnailWidth = 96.dp
private val tileBlockShape = RoundedCornerShape(12.dp)
private val textBlockShape = RoundedCornerShape(4.dp)
private val skeletonState = BookEpisodesSectionUiState.Loaded(
    bookId = BookId.GEN,
    coverUrl = null,
    areCoverAnimationsEnabled = false,
    episodeCount = 10,
    listenedCount = 0,
    percent = 0,
    isCompleted = false,
    continueAction = SeriesContinueUiModel(
        episodeNumber = 1,
        kind = ContinueEpisodeKind.START,
    ),
    isContinueLoading = false,
)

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
        EpisodesSeriesColumn(
            state = state,
            blockModifier = { Modifier },
            onContinueClick = { onEvent(BookEpisodesSectionUiEvent.OnContinueClick) },
        )
    }
}

/*
 * Why: the card itself with each part drawn as a block, so it takes the very height the loaded one will, at any width
 * and font size, and the chapters below don't move when the series comes. Only the size of skeletonState's texts counts.
 */
@Composable
internal fun BookDetailsEpisodesSkeleton() {
    val blockColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        EpisodesSeriesColumn(
            state = skeletonState,
            blockModifier = { shape ->
                Modifier.drawAsBlock(
                    color = blockColor,
                    shape = shape,
                )
            },
            onContinueClick = null,
            modifier = Modifier.shimmer(customShimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)),
        )
    }
}

private fun Modifier.drawAsBlock(
    color: Color,
    shape: Shape,
): Modifier = drawWithCache {
    val outline = shape.createOutline(
        size = size,
        layoutDirection = layoutDirection,
        density = this,
    )
    // Why: without drawContent, the part keeps its size and shows only the block.
    onDrawWithContent {
        drawOutline(
            outline = outline,
            color = color,
        )
    }
}

@Composable
private fun EpisodesSeriesColumn(
    state: BookEpisodesSectionUiState.Loaded,
    blockModifier: (Shape) -> Modifier,
    onContinueClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EpisodeSeriesTile(
                imageUrl = state.coverUrl,
                movingBookId = state.bookId.takeIf { state.areCoverAnimationsEnabled },
                modifier = blockModifier(tileBlockShape).width(thumbnailWidth),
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
                    modifier = blockModifier(textBlockShape),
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
                    modifier = blockModifier(textBlockShape),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.isCompleted) EpisodeSeriesCompletedBadge()
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = blockModifier(CircleShape),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { state.percent / FULL_PERCENT },
            modifier = blockModifier(CircleShape)
                .fillMaxWidth()
                .clearAndSetSemantics {},
        )
        state.continueAction?.let { continueAction ->
            val loadingLabel = stringResource(DesignSystemR.string.progress_dialog_loading)
            FilledTonalButton(
                onClick = { onContinueClick?.invoke() },
                modifier = blockModifier(CircleShape)
                    .fillMaxWidth()
                    .semantics { if (state.isContinueLoading) stateDescription = loadingLabel },
                enabled = onContinueClick != null,
            ) {
                ContinueIcon(
                    isLoading = state.isContinueLoading,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(
                    text = continueEpisodeLabel(
                        kind = continueAction.kind,
                        episodeNumber = continueAction.episodeNumber,
                    ),
                )
            }
        }
    }
}

// Why: the indicator takes the icon's size, so the label doesn't move while the tap waits.
@Composable
private fun ContinueIcon(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = modifier
                .size(24.dp)
                .padding(2.dp)
                .clearAndSetSemantics {},
            color = LocalContentColor.current,
            strokeWidth = 2.5.dp,
        )
    } else {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = modifier,
        )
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
                movingBookId = null,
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
