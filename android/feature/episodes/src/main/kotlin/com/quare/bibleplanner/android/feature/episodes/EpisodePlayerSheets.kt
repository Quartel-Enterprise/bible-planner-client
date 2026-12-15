package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListDefaults
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.sheet.SheetSwitchRow
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

// Why: the sheets belong to the player's state rather than the back stack, so rotating keeps the one that is open.
@Composable
internal fun EpisodePlayerSheetsContent(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val sheet = state.openSheet ?: return
    val onDismiss = { onEvent(EpisodePlayerUiEvent.OnSheetDismiss) }
    when (sheet) {
        EpisodePlayerSheet.SUBTITLES -> SubtitlesSheet(
            state = state,
            onEvent = onEvent,
            onDismiss = onDismiss,
        )

        EpisodePlayerSheet.AUDIO_LANGUAGE -> AudioLanguageSheet(
            state = state,
            onEvent = onEvent,
            onDismiss = onDismiss,
        )

        EpisodePlayerSheet.SPEED -> SpeedSheet(
            state = state,
            onEvent = onEvent,
            onDismiss = onDismiss,
        )

        EpisodePlayerSheet.SLEEP_TIMER -> SleepTimerSheet(
            state = state,
            onEvent = onEvent,
            onDismiss = onDismiss,
        )

        EpisodePlayerSheet.SETTINGS -> EpisodePlayerSettingsSheet(
            state = state,
            onEvent = onEvent,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun SubtitlesSheet(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_subtitles),
        onDismiss = onDismiss,
    ) {
        SheetSwitchRow(
            title = stringResource(R.string.episode_player_show_subtitles),
            subtitle = null,
            isChecked = state.isSubtitlesEnabled,
            onToggle = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled)) },
        )
        SheetSwitchRow(
            modifier = Modifier.padding(top = 8.dp),
            title = stringResource(R.string.episode_player_show_speaker),
            subtitle = stringResource(R.string.episode_player_show_speaker_description),
            isChecked = state.isSpeakerNameShown,
            onToggle = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled)) },
        )
    }
}

@Composable
private fun AudioLanguageSheet(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_audio_language),
        subtitle = stringResource(R.string.episode_player_audio_language_description),
        onDismiss = onDismiss,
    ) { sheetCloseGuard ->
        SegmentedListColumn(modifier = Modifier.selectableGroup()) {
            state.languages.forEach { language ->
                val isSelected = language == state.language
                SegmentedListRow(
                    modifier = Modifier.selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { sheetCloseGuard.close { onEvent(EpisodePlayerUiEvent.OnLanguageClick(language)) } },
                    ),
                    color = SegmentedListDefaults.sheetRowColor,
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                    )
                    Text(
                        text = stringResource(language.toNameRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedSheet(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_speed),
        onDismiss = onDismiss,
    ) { sheetCloseGuard ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.speedOptions.forEach { speed ->
                FilterChip(
                    selected = speed == state.speed,
                    onClick = { sheetCloseGuard.close { onEvent(EpisodePlayerUiEvent.OnSpeedClick(speed)) } },
                    label = { Text(text = speedText(speed)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerSheet(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val remaining = state.sleepTimer.remaining
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_sleep_timer),
        subtitle = remaining?.let { time ->
            stringResource(
                R.string.episode_player_sleep_timer_remaining,
                time.toClockText(),
            )
        },
        onDismiss = onDismiss,
    ) { sheetCloseGuard ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.sleepTimer.options.forEach { option ->
                FilterChip(
                    selected = option == state.sleepTimer.selectedOption,
                    onClick = { sheetCloseGuard.close { onEvent(EpisodePlayerUiEvent.OnSleepTimerClick(option)) } },
                    label = { Text(text = option.toLabel()) },
                )
            }
        }
    }
}
