package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesCompletedBadge
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesTile
import com.quare.bibleplanner.android.designsystem.episode.episodeProgressLabel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private const val FULL_PERCENT = 100f
private const val COMING_SOON_ALPHA = 0.5f
private val rowMinHeight = 72.dp
private val thumbnailWidth = 88.dp

@Composable
internal fun EpisodesBookRow(
    book: EpisodeBookUiModel,
    isOpen: Boolean,
    areCoverAnimationsEnabled: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: a book still coming has nothing to open, so its row isn't a button and is read as one item.
    if (book.isComingSoon) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            EpisodesBookRowContent(
                book = book,
                areCoverAnimationsEnabled = false,
            )
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            // Why: the series open in the panel beside the list is marked in it.
            color = if (isOpen) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ) {
            EpisodesBookRowContent(
                book = book,
                areCoverAnimationsEnabled = areCoverAnimationsEnabled,
            )
        }
    }
}

@Composable
private fun EpisodesBookRowContent(
    book: EpisodeBookUiModel,
    areCoverAnimationsEnabled: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .padding(
                start = 12.dp,
                top = 10.dp,
                end = 8.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EpisodeSeriesTile(
            imageUrl = book.coverUrl,
            movingBookId = book.bookId.takeIf { areCoverAnimationsEnabled },
            modifier = Modifier
                .width(thumbnailWidth)
                .alpha(if (book.isComingSoon) COMING_SOON_ALPHA else 1f),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = book.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (book.isComingSoon) {
                Text(
                    text = stringResource(DesignSystemR.string.episode_series_coming_soon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                EpisodesBookProgressContent(book = book)
            }
        }
        if (!book.isComingSoon) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Why: a series nobody started says what it has and what it costs, since a bar at 0% says neither.
@Composable
private fun EpisodesBookProgressContent(book: EpisodeBookUiModel) {
    val access = book.unstartedAccess
    Text(
        text = if (access == null) {
            episodeProgressLabel(
                listenedCount = book.listenedCount,
                episodeCount = book.episodeCount,
                percent = book.percent,
            )
        } else {
            unstartedSeriesLabel(
                episodeCount = book.episodeCount,
                access = access,
            )
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (book.isCompleted) EpisodeSeriesCompletedBadge()
    if (access == null) {
        LinearProgressIndicator(
            progress = { book.percent / FULL_PERCENT },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clearAndSetSemantics {},
        )
    }
}
