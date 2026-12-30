package com.quare.bibleplanner.wear.episodes

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.VolumePlayerScreen
import com.quare.bibleplanner.wear.component.getSleepTimerLabel
import com.quare.bibleplanner.wear.component.isAmbient
import com.quare.bibleplanner.wear.component.rememberCoverPainterOrNull
import com.quare.bibleplanner.wear.component.toSpeedLabel

@Composable
internal fun PlayingEpisodeScreen(
    state: WatchEpisodePlayerUiState.Player,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    val coverPainter = rememberCoverPainterOrNull(state.coverUrl)
    val isAmbient = isAmbient()
    VolumePlayerScreen(isTopEdgeToEdge = coverPainter != null) { transformationSpec ->
        item {
            if (coverPainter == null) {
                EpisodeItem(
                    state = state,
                    isAmbient = isAmbient,
                    onEvent = onEvent,
                )
            } else {
                EpisodeCoverItem(
                    state = state,
                    coverPainter = coverPainter,
                    isAmbient = isAmbient,
                    onEvent = onEvent,
                )
            }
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
    isAmbient: Boolean,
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
        if (state.isCaptionShown) EpisodeCaptionText(state.caption)
        EpisodePlaybackRow(
            isPlaying = state.isPlaying,
            playPauseStyle = if (isAmbient) {
                PlayPauseStyle.Outlined(isRingPlaceKept = false)
            } else {
                PlayPauseStyle.Filled
            },
            onEvent = onEvent,
        )
        SecondaryText(text = state.getTimesLabel())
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
internal fun WatchEpisodePlayerUiState.Player.getTimesLabel(): String = stringResource(
    R.string.wear_episode_time,
    DateUtils.formatElapsedTime(positionSeconds),
    DateUtils.formatElapsedTime(durationSeconds),
)

@Composable
private fun WatchEpisodePlayerUiState.Player.getPositionLabel(): String {
    val bookName = bookId.getBookName()
    return episodeCount?.let { count ->
        stringResource(R.string.wear_episode_position, bookName, episodeNumber, count)
    } ?: stringResource(R.string.wear_episode_position_only, bookName, episodeNumber)
}
