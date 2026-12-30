package com.quare.bibleplanner.wear.listening

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.IconCompactButton
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.PlaybackRowItem
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.VolumePlayerScreen
import com.quare.bibleplanner.wear.component.getSleepTimerLabel
import com.quare.bibleplanner.wear.component.toSpeedLabel

@Composable
internal fun WearListeningPlayerScreen(
    state: WatchListeningUiState.Player,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    VolumePlayerScreen(isTopEdgeToEdge = false) { transformationSpec ->
        item {
            PlayerItem(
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
private fun PlayerItem(
    state: WatchListeningUiState.Player,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SecondaryText(
            text = stringResource(
                R.string.wear_listening_position,
                state.title,
                state.verseNumber,
                state.lastVerseNumber,
            ),
        )
        ReadVerseText(
            text = state.verseText,
            readRange = state.readRange,
            isWordHighlighted = state.settings.isWordHighlightEnabled,
        )
        PlaybackRowItem(
            isPlaying = state.isPlaying,
            playPauseStyle = PlayPauseStyle.Filled,
            backwardIcon = Icons.Default.SkipPrevious,
            backwardDescription = stringResource(R.string.wear_listening_previous_verse),
            forwardIcon = Icons.Default.SkipNext,
            forwardDescription = stringResource(R.string.wear_listening_next_verse),
            onBackwardClick = { onEvent(WatchListeningUiEvent.OnPreviousVerseClick) },
            onPlayPauseClick = { onEvent(WatchListeningUiEvent.OnPlayPauseClick) },
            onForwardClick = { onEvent(WatchListeningUiEvent.OnNextVerseClick) },
        )
        SecondaryText(
            text = pluralStringResource(
                R.plurals.wear_listening_remaining_minutes,
                state.remainingMinutes,
                state.remainingMinutes,
            ),
        )
    }
}

private fun TransformingLazyColumnScope.optionItems(
    state: WatchListeningUiState.Player,
    transformationSpec: TransformationSpec,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    item {
        FilledTonalButton(
            onClick = { onEvent(WatchListeningUiEvent.OnSpeedClick) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = { Text(text = state.settings.speed.toSpeedLabel()) },
        ) {
            Text(text = stringResource(R.string.wear_listening_speed))
        }
    }
    item {
        SwitchButton(
            checked = state.settings.isAutoNextEnabled,
            onCheckedChange = { isEnabled -> onEvent(WatchListeningUiEvent.OnAutoNextToggle(isEnabled)) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = stringResource(R.string.wear_listening_auto_next))
        }
    }
    item {
        FilledTonalButton(
            onClick = { onEvent(WatchListeningUiEvent.OnSleepTimerClick) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = {
                Text(
                    text = getSleepTimerLabel(
                        option = state.sleepTimer,
                        endLabel = stringResource(R.string.wear_listening_timer_end_of_chapter),
                    ),
                )
            },
        ) {
            Text(text = stringResource(R.string.wear_listening_sleep_timer))
        }
    }
    item {
        SwitchButton(
            checked = state.settings.isWordHighlightEnabled,
            onCheckedChange = { isEnabled -> onEvent(WatchListeningUiEvent.OnWordHighlightToggle(isEnabled)) },
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = stringResource(R.string.wear_listening_word_highlight))
        }
    }
    item { SecondaryText(text = stringResource(R.string.wear_listening_ai_voices)) }
    item {
        IconCompactButton(
            icon = Icons.Default.Stop,
            text = stringResource(R.string.wear_listening_stop),
            onClick = { onEvent(WatchListeningUiEvent.OnStopClick) },
        )
    }
}
