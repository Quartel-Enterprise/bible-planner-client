package com.quare.bibleplanner.wear.listening

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.LevelIndicator
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.touchTargetAwareSize
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.audio.WearVolume
import com.quare.bibleplanner.wear.component.SecondaryText
import java.text.NumberFormat
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

// Why: the crown is the volume here, as in every player of Wear OS, so the options below scroll by touch.
@Composable
internal fun WearListeningPlayerScreen(
    state: WatchListeningUiState.Player,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    VolumeCrownItem {
        ScreenScaffold(scrollState = columnState) { contentPadding ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally,
                rotaryScrollableBehavior = null,
            ) {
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
    }
}

@Composable
private fun VolumeCrownItem(content: @Composable () -> Unit) {
    val visibleTime = 2.seconds
    val context = LocalContext.current
    val volume = remember { WearVolume(checkNotNull(context.getSystemService<AudioManager>())) }
    val focusRequester = remember { FocusRequester() }
    var turnCount by remember { mutableIntStateOf(0) }
    var isLevelVisible by remember { mutableStateOf(false) }
    LaunchedEffect(turnCount) {
        if (turnCount == 0) return@LaunchedEffect
        isLevelVisible = true
        delay(visibleTime)
        isLevelVisible = false
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                volume.turn(event.verticalScrollPixels)
                turnCount++
                true
            }.requestFocusOnHierarchyActive()
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        content()
        AnimatedVisibility(
            visible = isLevelVisible,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LevelIndicator(value = { volume.level })
        }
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
            onEvent = onEvent,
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

@Composable
private fun PlaybackRowItem(
    isPlaying: Boolean,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = { onEvent(WatchListeningUiEvent.OnPreviousVerseClick) },
            modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.SmallButtonSize),
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = stringResource(R.string.wear_listening_previous_verse),
            )
        }
        FilledIconButton(
            onClick = { onEvent(WatchListeningUiEvent.OnPlayPauseClick) },
            modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.DefaultButtonSize),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.wear_listening_pause else R.string.wear_listening_play,
                ),
            )
        }
        FilledTonalIconButton(
            onClick = { onEvent(WatchListeningUiEvent.OnNextVerseClick) },
            modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.SmallButtonSize),
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = stringResource(R.string.wear_listening_next_verse),
            )
        }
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
            secondaryLabel = { Text(text = getSleepTimerLabel(state.sleepTimer)) },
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
        CompactButton(
            onClick = { onEvent(WatchListeningUiEvent.OnStopClick) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(CompactButtonDefaults.ExtraSmallIconSize),
                )
            },
            colors = ButtonDefaults.filledTonalButtonColors(),
        ) {
            Text(text = stringResource(R.string.wear_listening_stop))
        }
    }
}

@Composable
private fun getSleepTimerLabel(option: ListeningSleepTimerOption): String = when (option) {
    ListeningSleepTimerOption.OFF -> stringResource(R.string.wear_listening_timer_off)

    ListeningSleepTimerOption.FIFTEEN_MINUTES -> stringResource(R.string.wear_listening_timer_minutes, 15)

    ListeningSleepTimerOption.THIRTY_MINUTES -> stringResource(R.string.wear_listening_timer_minutes, 30)

    ListeningSleepTimerOption.END_OF_CHAPTER -> stringResource(R.string.wear_listening_timer_end_of_chapter)
}

private fun Float.toSpeedLabel(): String {
    val format = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 2
    }
    return "${format.format(this)}×"
}
