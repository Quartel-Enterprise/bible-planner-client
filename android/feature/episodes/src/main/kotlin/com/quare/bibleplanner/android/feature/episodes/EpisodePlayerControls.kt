package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

private const val DISABLED_ALPHA = 0.38f
private val playButtonSize = 68.dp
private val skipButtonSize = 52.dp

@Composable
// Why: until the watch page ships, the Video | Podcast switch flips "audio only" (Podcast turns it on).
internal fun EpisodeModeToggle(
    isAudioOnly: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(false, true)
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == isAudioOnly,
                onClick = { if (option != isAudioOnly) onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(option)) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size,
                ),
            ) {
                Text(
                    text = stringResource(
                        if (!option) {
                            R.string.episode_player_mode_video
                        } else {
                            R.string.episode_player_mode_podcast
                        },
                    ),
                )
            }
        }
    }
}

@Composable
internal fun EpisodeHeading(
    state: EpisodePlayerUiState.Loaded,
    modifier: Modifier = Modifier,
) {
    val episodeLabel = state.episodeCount?.let { count ->
        stringResource(
            R.string.episode_player_episode_of,
            state.episodeNumber,
            count,
        )
    } ?: stringResource(
        R.string.episode_player_episode,
        state.episodeNumber,
    )
    val chapters = chaptersText(
        bookName = state.bookName,
        firstChapter = state.firstChapter,
        lastChapter = state.lastChapter,
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = displaySerifFontFamily,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(chapters, episodeLabel).joinToString(separator = " · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Why: the bar follows the player until the person lets go, so a drag isn't pulled back by the playback ticks.
@Composable
internal fun EpisodeProgressSlider(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onScrubbingChange: (Boolean) -> Unit = {},
) {
    // Why: a drag belongs to the episode it began on, so the next episode starts with the bar at its own position.
    var draggedSeconds by remember(state.bookId, state.episodeNumber) { mutableStateOf<Float?>(null) }
    val durationSeconds = state.duration
        .toDouble(DurationUnit.SECONDS)
        .toFloat()
        .coerceAtLeast(1f)
    val positionSeconds = state.position.toDouble(DurationUnit.SECONDS).toFloat()
    val shownSeconds = (draggedSeconds ?: positionSeconds).coerceIn(0f, durationSeconds)
    val shownPosition = shownSeconds.toDouble().seconds
    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = shownSeconds,
            valueRange = 0f..durationSeconds,
            enabled = state.status != EpisodePlayerStatus.FAILED,
            onValueChange = { value ->
                if (draggedSeconds == null) onScrubbingChange(true)
                draggedSeconds = value
            },
            onValueChangeFinished = {
                draggedSeconds?.let { value -> onEvent(EpisodePlayerUiEvent.OnSeek(value.toDouble())) }
                draggedSeconds = null
                onScrubbingChange(false)
            },
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                modifier = Modifier.weight(1f),
                text = shownPosition.toClockText(),
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
            )
            Text(
                text = stringResource(
                    R.string.episode_player_remaining,
                    (state.duration - shownPosition).coerceAtLeast(Duration.ZERO).toClockText(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
            )
        }
    }
}

@Composable
internal fun EpisodePlaybackButtonsRow(
    status: EpisodePlayerStatus,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val isPlaying = status == EpisodePlayerStatus.PLAYING
    val canSkip = status != EpisodePlayerStatus.FAILED && status != EpisodePlayerStatus.LOADING
    val skipTint = if (canSkip) contentColor else contentColor.copy(alpha = DISABLED_ALPHA)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 20.dp,
            alignment = Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            modifier = Modifier.size(skipButtonSize),
            enabled = canSkip,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipBackwardClick) },
        ) {
            Icon(
                modifier = Modifier.size(32.dp),
                imageVector = Icons.Rounded.FastRewind,
                contentDescription = stringResource(R.string.episode_player_skip_backward),
                tint = skipTint,
            )
        }
        FilledIconButton(
            modifier = Modifier.size(playButtonSize),
            onClick = { onEvent(EpisodePlayerUiEvent.OnPlayPauseClick) },
        ) {
            if (status == EpisodePlayerStatus.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    modifier = Modifier.size(38.dp),
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.episode_player_pause else R.string.episode_player_play,
                    ),
                )
            }
        }
        IconButton(
            modifier = Modifier.size(skipButtonSize),
            enabled = canSkip,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipForwardClick) },
        ) {
            Icon(
                modifier = Modifier.size(32.dp),
                imageVector = Icons.Rounded.FastForward,
                contentDescription = stringResource(R.string.episode_player_skip_forward),
                tint = skipTint,
            )
        }
    }
}

@Composable
internal fun EpisodeSecondaryActionsRow(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SecondaryAction(
            icon = Icons.Rounded.Speed,
            label = speedText(state.speed),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED)) },
        )
        SecondaryAction(
            icon = Icons.Rounded.ClosedCaption,
            label = stringResource(R.string.episode_player_subtitles),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SUBTITLES)) },
        )
        SecondaryAction(
            icon = Icons.Rounded.Language,
            label = stringResource(state.language.toNameRes()),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.AUDIO_LANGUAGE)) },
        )
        SecondaryAction(
            icon = Icons.Rounded.Bedtime,
            label = state.sleepTimer.remaining?.toClockText() ?: stringResource(R.string.episode_player_sleep_timer),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SLEEP_TIMER)) },
        )
    }
}

@Composable
private fun SecondaryAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun EpisodeNextCard(
    next: EpisodeNextUiModel,
    bookName: String,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            modifier = Modifier.padding(bottom = 8.dp),
            text = stringResource(R.string.episode_player_up_next),
            style = MaterialTheme.typography.titleSmall,
        )
        Surface(
            onClick = { onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick) },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.episodes_episode_number,
                        next.number,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = next.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val chapters = chaptersText(
                        bookName = bookName,
                        firstChapter = next.firstChapter,
                        lastChapter = next.lastChapter,
                    )
                    val duration = stringResource(
                        R.string.episodes_duration_minutes,
                        next.durationMinutes,
                    )
                    Text(
                        text = listOfNotNull(chapters, duration).joinToString(separator = " · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (next.isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.episodes_state_pro),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}
