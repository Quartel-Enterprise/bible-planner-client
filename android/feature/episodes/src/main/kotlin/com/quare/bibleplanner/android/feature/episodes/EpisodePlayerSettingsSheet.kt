package com.quare.bibleplanner.android.feature.episodes

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private val settingRowMinHeight = 52.dp

/*
 * Why: the gear's one sheet. A setting with a value opens its own sheet in this one's place; the switches change at
 * once, so the person sees the stage follow them.
 */
@Composable
internal fun EpisodePlayerSettingsSheet(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_settings),
        onDismiss = onDismiss,
    ) { sheetCloseGuard ->
        val openSheet = { sheet: EpisodePlayerSheet ->
            sheetCloseGuard.close { onEvent(EpisodePlayerUiEvent.OnSheetOpen(sheet)) }
        }
        SettingValueRow(
            icon = Icons.Rounded.Speed,
            title = stringResource(R.string.episode_player_speed),
            value = speedText(state.speed),
            onClick = { openSheet(EpisodePlayerSheet.SPEED) },
        )
        SettingSwitchRow(
            icon = Icons.Rounded.ClosedCaption,
            title = stringResource(R.string.episode_player_show_subtitles),
            isChecked = state.isSubtitlesEnabled,
            onToggle = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled)) },
        )
        SettingSwitchRow(
            icon = Icons.Rounded.RecordVoiceOver,
            title = stringResource(R.string.episode_player_show_speaker),
            isChecked = state.isSpeakerNameShown,
            onToggle = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled)) },
        )
        SettingValueRow(
            icon = Icons.Rounded.Language,
            title = stringResource(R.string.episode_player_audio_language),
            value = stringResource(state.language.toNameRes()),
            onClick = { openSheet(EpisodePlayerSheet.AUDIO_LANGUAGE) },
        )
        SettingValueRow(
            icon = Icons.Rounded.Bedtime,
            title = stringResource(R.string.episode_player_sleep_timer),
            value = state.sleepTimer.remaining?.toClockText() ?: state.sleepTimer.selectedOption.toLabel(),
            onClick = { openSheet(EpisodePlayerSheet.SLEEP_TIMER) },
        )
        SettingSwitchRow(
            icon = Icons.Rounded.Headphones,
            title = stringResource(R.string.episode_player_audio_only),
            isChecked = state.isAudioOnly,
            onToggle = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled)) },
        )
        /*
         * Why: the keys are changed by pressing them, so without a keyboard there is nothing to do there; one folded
         * away behind a tablet's cover still reports its type, but not as shown.
         */
        val configuration = LocalConfiguration.current
        val hasKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
            configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        if (hasKeyboard) {
            SettingValueRow(
                icon = Icons.Rounded.Keyboard,
                title = stringResource(R.string.episode_player_shortcuts),
                value = "",
                onClick = { openSheet(EpisodePlayerSheet.SHORTCUTS) },
            )
        }
    }
}

@Composable
private fun SettingValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    SettingRow(
        icon = icon,
        title = title,
        modifier = Modifier.clickable(
            role = Role.Button,
            onClick = onClick,
        ),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SettingRow(
        icon = icon,
        title = title,
        modifier = Modifier.toggleable(
            value = isChecked,
            role = Role.Switch,
            onValueChange = onToggle,
        ),
    ) {
        Switch(
            checked = isChecked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = settingRowMinHeight),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}
