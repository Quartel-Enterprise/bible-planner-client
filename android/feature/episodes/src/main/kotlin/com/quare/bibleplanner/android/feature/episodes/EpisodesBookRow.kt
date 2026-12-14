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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesCompletedBadge
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesTile
import com.quare.bibleplanner.android.designsystem.episode.episodeProgressLabel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel

private const val FULL_PERCENT = 100f
private val rowMinHeight = 72.dp
private val thumbnailWidth = 88.dp

@Composable
internal fun EpisodesBookRow(
    book: EpisodeBookUiModel,
    isOpen: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        // Why: the series open in the panel beside the list is marked in it.
        color = if (isOpen) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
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
            EpisodeSeriesTile(modifier = Modifier.width(thumbnailWidth))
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
                Text(
                    text = episodeProgressLabel(
                        listenedCount = book.listenedCount,
                        episodeCount = book.episodeCount,
                        percent = book.percent,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (book.isCompleted) EpisodeSeriesCompletedBadge()
                LinearProgressIndicator(
                    progress = { book.percent / FULL_PERCENT },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .clearAndSetSemantics {},
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
