package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesCompletedBadge
import com.quare.bibleplanner.android.designsystem.episode.EpisodeSeriesTile
import com.quare.bibleplanner.android.designsystem.episode.continueEpisodeLabel
import com.quare.bibleplanner.android.designsystem.episode.episodeProgressLabel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState

private const val FULL_PERCENT = 100f
private val thumbnailWidth = 144.dp

@Composable
internal fun EpisodeSeriesHeader(
    state: EpisodeSeriesUiState.Loaded,
    onContinueClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EpisodeSeriesTile(
                imageUrl = state.coverUrl,
                movingBookId = state.bookId.takeIf { state.areCoverAnimationsEnabled },
                modifier = Modifier.width(thumbnailWidth),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = pluralStringResource(
                        R.plurals.episodes_count,
                        state.episodeCount,
                        state.episodeCount,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = episodeProgressLabel(
                        listenedCount = state.listenedCount,
                        episodeCount = state.episodeCount,
                        percent = state.percent,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.isCompleted) EpisodeSeriesCompletedBadge()
            }
        }
        LinearProgressIndicator(
            progress = { state.percent / FULL_PERCENT },
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
        )
        state.continueAction?.let { continueAction ->
            Button(
                onClick = onContinueClick,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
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
