package com.quare.bibleplanner.android.feature.readingreminder

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.date.isSystem24HourFormat
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import kotlinx.datetime.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingReminderTimePicker(
    time: LocalTime,
    onEvent: (ReadingReminderUiEvent) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = time.hour,
        initialMinute = time.minute,
        is24Hour = isSystem24HourFormat(),
    )
    val onDismiss = { onEvent(ReadingReminderUiEvent.OnTimePickerDismiss) }
    TimePickerDialog(
        modifier = Modifier.foldHalfDialog(),
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onEvent(
                        ReadingReminderUiEvent.OnTimeSelected(
                            hour = state.hour,
                            minute = state.minute,
                        ),
                    )
                },
            ) {
                Text(text = stringResource(R.string.reading_reminder_time_confirm))
            }
        },
        title = { Text(text = stringResource(R.string.reading_reminder_time_title)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.reading_reminder_time_cancel))
            }
        },
    ) {
        TimePicker(state = state)
    }
}
