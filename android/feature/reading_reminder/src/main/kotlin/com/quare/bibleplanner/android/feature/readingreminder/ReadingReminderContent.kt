package com.quare.bibleplanner.android.feature.readingreminder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberTimeLabel
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListDefaults
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiState
import software.quare.loadable.valueOrNull

private const val BLOCKED_ALPHA = 0.5f
private val noticeShape = RoundedCornerShape(20.dp)
private val settingsButtonShape = RoundedCornerShape(16.dp)

@Composable
internal fun ReadingReminderContent(
    uiState: ReadingReminderUiState,
    onEvent: (ReadingReminderUiEvent) -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.reading_reminder_title),
        onDismiss = { onEvent(ReadingReminderUiEvent.OnDismiss) },
    ) {
        // Why: the settings come from the device in a frame or two, so there is no skeleton to flash.
        uiState.content.valueOrNull()?.let { content ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ReminderSection(
                    content = content,
                    onEvent = onEvent,
                )
                if (content.isBlockedBySystem) {
                    BlockedMessage(onOpenSettings = { onEvent(ReadingReminderUiEvent.OnOpenSettingsClick) })
                } else {
                    Text(
                        text = stringResource(R.string.reading_reminder_description),
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (uiState.isTimePickerVisible) {
                ReadingReminderTimePicker(
                    time = content.time,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun ReminderSection(
    content: ReadingReminderContentModel,
    onEvent: (ReadingReminderUiEvent) -> Unit,
) {
    val isUsable = !content.isBlockedBySystem
    SegmentedListColumn(modifier = Modifier.alpha(if (isUsable) 1f else BLOCKED_ALPHA)) {
        SegmentedListRow(
            modifier = Modifier.toggleable(
                value = content.isOn,
                enabled = isUsable,
                role = Role.Switch,
                onValueChange = { isOn -> onEvent(ReadingReminderUiEvent.OnToggleClick(isOn)) },
            ),
            color = SegmentedListDefaults.sheetRowColor,
        ) {
            RowTitle(
                text = stringResource(R.string.reading_reminder_every_day),
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = content.isOn,
                onCheckedChange = null,
                enabled = isUsable,
            )
        }
        SegmentedListRow(
            onClick = { onEvent(ReadingReminderUiEvent.OnTimeClick) }.takeIf { isUsable },
            color = SegmentedListDefaults.sheetRowColor,
        ) {
            RowTitle(
                text = stringResource(R.string.reading_reminder_time),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = rememberTimeLabel(content.time),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowTitle(
    text: String,
    modifier: Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun BlockedMessage(onOpenSettings: () -> Unit) {
    Text(
        text = stringResource(R.string.reading_reminder_blocked),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clip(noticeShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
        style = MaterialTheme.typography.bodyMedium,
    )
    FilledTonalButton(
        onClick = onOpenSettings,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = settingsButtonShape,
    ) {
        Text(
            text = stringResource(R.string.reading_reminder_open_settings),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
