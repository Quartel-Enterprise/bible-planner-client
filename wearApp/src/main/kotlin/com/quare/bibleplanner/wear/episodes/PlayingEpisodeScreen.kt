package com.quare.bibleplanner.wear.episodes

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.PlaybackRowItem
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.VolumePlayerScreen
import com.quare.bibleplanner.wear.component.getSleepTimerLabel
import com.quare.bibleplanner.wear.component.toSpeedLabel

private const val CAPTION_LINES = 2

@Composable
internal fun PlayingEpisodeScreen(
    state: WatchEpisodePlayerUiState.Player,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    VolumePlayerScreen { transformationSpec ->
        item {
            EpisodeItem(
                state = state,
                onEvent = onEvent,
            )
        }
        optionItems(
            state = state,
            transformationSpec = transformationSpec,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun EpisodeItem(
    state: WatchEpisodePlayerUiState.Player,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SecondaryText(text = state.getPositionLabel())
        Text(
            text = state.title,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        if (state.isCaptionShown) {
            Text(
                text = state.caption.orEmpty(),
                textAlign = TextAlign.Center,
                minLines = CAPTION_LINES,
                maxLines = CAPTION_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        PlaybackRowItem(
            isPlaying = state.isPlaying,
            backwardIcon = Icons.Default.Replay10,
            backwardDescription = stringResource(R.string.wear_episode_skip_backward),
            forwardIcon = Icons.Default.Forward10,
            forwardDescription = stringResource(R.string.wear_episode_skip_forward),
            onBackwardClick = { onEvent(WatchEpisodePlayerUiEvent.OnSkipBackwardClick) },
            onPlayPauseClick = { onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick) },
            onForwardClick = { onEvent(WatchEpisodePlayerUiEvent.OnSkipForwardClick) },
        )
        SecondaryText(
            text = stringResource(
                R.string.wear_episode_time,
                DateUtils.formatElapsedTime(state.positionSeconds),
                DateUtils.formatElapsedTime(state.durationSeconds),
            ),
        )
    }
}

private fun TransformingLazyColumnScope.optionItems(
    state: WatchEpisodePlayerUiState.Player,
    transformationSpec: TransformationSpec,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    item {
        FilledTonalButton(
            onClick = { onEvent(WatchEpisodePlayerUiEvent.OnSpeedClick) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = { Text(text = state.speed.toSpeedLabel()) },
        ) {
            Text(text = stringResource(R.string.wear_listening_speed))
        }
    }
    item {
        FilledTonalButton(
            onClick = { onEvent(WatchEpisodePlayerUiEvent.OnSleepTimerClick) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = {
                Text(
                    text = getSleepTimerLabel(
                        option = state.sleepTimer,
                        endLabel = stringResource(R.string.wear_episode_timer_end),
                    ),
                )
            },
        ) {
            Text(text = stringResource(R.string.wear_listening_sleep_timer))
        }
    }
    item {
        SwitchButton(
            checked = state.isCaptionShown,
            onCheckedChange = { isEnabled -> onEvent(WatchEpisodePlayerUiEvent.OnCaptionToggle(isEnabled)) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = stringResource(R.string.wear_episode_show_caption))
        }
    }
    item {
        FilledTonalButton(
            onClick = { onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(
                text = stringResource(
                    if (state.isCompleted) {
                        R.string.wear_episode_mark_not_completed
                    } else {
                        R.string.wear_episode_mark_completed
                    },
                ),
            )
        }
    }
    state.chapterNumber?.let { chapterNumber ->
        item {
            FilledTonalButton(
                onClick = { onEvent(WatchEpisodePlayerUiEvent.OnReadChapterClick) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                transformation = SurfaceTransformation(transformationSpec),
            ) {
                Text(
                    text = stringResource(
                        R.string.wear_episode_read_chapter,
                        state.bookId.getBookName(),
                        chapterNumber,
                    ),
                )
            }
        }
    }
    item { SecondaryText(text = stringResource(R.string.wear_listening_ai_voices)) }
}

@Composable
private fun WatchEpisodePlayerUiState.Player.getPositionLabel(): String {
    val bookName = bookId.getBookName()
    return episodeCount?.let { count ->
        stringResource(R.string.wear_episode_position, bookName, episodeNumber, count)
    } ?: stringResource(R.string.wear_episode_position_only, bookName, episodeNumber)
}
