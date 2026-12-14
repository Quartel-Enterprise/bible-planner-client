package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.RemoveDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeTile
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

private const val STATE_SEPARATOR = ", "
private const val META_SEPARATOR = " · "
private val thumbnailWidth = 112.dp
private val trailingSize = 40.dp
private val loadingIndicatorSize = 20.dp

@Composable
internal fun EpisodeRow(
    row: EpisodeRowUiModel,
    shape: Shape,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onListenedToggle: (isListened: Boolean) -> Unit,
) {
    val stateText = row.toStateText()
    val hapticFeedback = LocalHapticFeedback.current
    var isMenuExpanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { if (stateText.isNotEmpty()) stateDescription = stateText },
        shape = shape,
        color = if (row.playback == EpisodeRowPlayback.NONE) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.episodes_row_options),
                    onLongClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        isMenuExpanded = true
                    },
                    onClick = onClick,
                ).padding(
                    start = 12.dp,
                    top = 10.dp,
                    end = 8.dp,
                    bottom = 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EpisodeTile(
                episodeNumber = row.number,
                progressPercent = row.progressPercent,
                isFinished = row.isFinished,
                isLocked = row.isLocked,
                modifier = Modifier.width(thumbnailWidth),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.episodes_episode_number,
                        row.number,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.toMetaText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            EpisodeRowDownloadButton(
                episodeNumber = row.number,
                download = row.download,
                onDownloadClick = onDownloadClick,
                onCancelClick = onCancelDownloadClick,
                onDeleteClick = onDeleteDownloadClick,
            )
            EpisodeRowTrailingIcon(row)
        }
        EpisodeRowMenu(
            isFinished = row.isFinished,
            isExpanded = isMenuExpanded,
            onDismiss = { isMenuExpanded = false },
            onListenedToggle = { isListened ->
                isMenuExpanded = false
                onListenedToggle(isListened)
            },
        )
    }
}

// Why: a long-press opens it, as on the other platforms' context menus; it offers the opposite of what the row is.
@Composable
private fun EpisodeRowMenu(
    isFinished: Boolean,
    isExpanded: Boolean,
    onDismiss: () -> Unit,
    onListenedToggle: (isListened: Boolean) -> Unit,
) {
    DropdownMenu(
        expanded = isExpanded,
        onDismissRequest = onDismiss,
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(
                        if (isFinished) R.string.episodes_mark_not_listened else R.string.episodes_mark_listened,
                    ),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isFinished) Icons.Outlined.RemoveDone else Icons.Filled.CheckCircle,
                    contentDescription = null,
                )
            },
            onClick = { onListenedToggle(!isFinished) },
        )
    }
}

@Composable
private fun EpisodeRowTrailingIcon(row: EpisodeRowUiModel) {
    Box(
        modifier = Modifier.size(trailingSize),
        contentAlignment = Alignment.Center,
    ) {
        when {
            row.playback == EpisodeRowPlayback.LOADING -> CircularProgressIndicator(
                modifier = Modifier.size(loadingIndicatorSize),
                strokeWidth = 2.dp,
            )

            // Why: a tap on the playing row opens the player rather than pausing, so it shows that it plays, not a pause.
            row.playback == EpisodeRowPlayback.PLAYING -> Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )

            row.isLocked -> Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun EpisodeRowUiModel.toMetaText(): String {
    val duration = stringResource(
        R.string.episodes_duration_minutes,
        durationMinutes,
    )
    val first = firstChapter
    val last = lastChapter
    val chapters = when {
        first == null || last == null -> null

        first == last -> stringResource(
            R.string.episodes_chapter,
            first,
        )

        else -> stringResource(
            R.string.episodes_chapters_range,
            first,
            last,
        )
    }
    return listOfNotNull(
        chapters,
        duration,
    ).joinToString(META_SEPARATOR)
}

// Why: the thumbnail and the trailing icon are pictures, so a screen reader hears their meaning here.
@Composable
private fun EpisodeRowUiModel.toStateText(): String = listOfNotNull(
    stringResource(R.string.episodes_state_pro).takeIf { isLocked },
    stringResource(R.string.episodes_state_listened).takeIf { isFinished },
    stringResource(R.string.episodes_state_playing).takeIf { playback == EpisodeRowPlayback.PLAYING },
    stringResource(R.string.episodes_state_paused).takeIf { playback == EpisodeRowPlayback.PAUSED },
    stringResource(R.string.episodes_download_downloaded).takeIf { download == EpisodeRowDownload.Downloaded },
).joinToString(STATE_SEPARATOR)
