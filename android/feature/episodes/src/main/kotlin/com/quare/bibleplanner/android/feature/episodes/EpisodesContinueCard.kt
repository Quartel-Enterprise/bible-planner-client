package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeTile
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel

private val cardShape = RoundedCornerShape(20.dp)
private val thumbnailWidth = 128.dp
private val playButtonSize = 40.dp
private val proContinuationMinHeight = 56.dp
private val proContinuationIconSize = 20.dp

@Composable
internal fun EpisodesContinueCard(
    continueListening: EpisodesContinueUiModel,
    onClick: () -> Unit,
    onProContinuationClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            SuggestedEpisodeRow(
                continueListening = continueListening,
                onClick = onClick,
            )
            continueListening.proContinuation?.let { proContinuation ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProContinuationRow(
                    proContinuation = proContinuation,
                    onClick = onProContinuationClick,
                )
            }
        }
    }
}

@Composable
private fun SuggestedEpisodeRow(
    continueListening: EpisodesContinueUiModel,
    onClick: () -> Unit,
) {
    val lockedState = stringResource(R.string.episodes_state_pro)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).semantics { if (continueListening.isLocked) stateDescription = lockedState }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EpisodeTile(
            episodeNumber = continueListening.episodeNumber,
            progressPercent = continueListening.progressPercent,
            isFinished = continueListening.isFinished,
            isLocked = continueListening.isLocked,
            imageUrl = continueListening.thumbnailUrl,
            modifier = Modifier.width(thumbnailWidth),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = suggestionBookLabel(continueListening),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = continueListening.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = suggestionActionLabel(continueListening),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(playButtonSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (continueListening.isLocked) Icons.Default.Lock else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun ProContinuationRow(
    proContinuation: EpisodesProContinuationUiModel,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = proContinuationMinHeight)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).padding(
                horizontal = 16.dp,
                vertical = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(proContinuationIconSize),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.episodes_continue_book,
                    proContinuation.bookName,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    R.string.episodes_continue_book_episode,
                    proContinuation.episodeNumber,
                    proContinuation.title,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(R.string.episodes_pro),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
