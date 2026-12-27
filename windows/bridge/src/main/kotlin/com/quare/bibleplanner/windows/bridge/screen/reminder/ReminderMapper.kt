package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiAction
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent

internal class ReminderMapper {
    fun mapReminder(content: ReadingReminderContentModel): ReadingReminderState = ReadingReminderState(
        isOn = content.isOn,
        time = content.time,
        isBlocked = content.isBlockedBySystem,
    )

    fun mapEvent(event: ReadingReminderEvent): ReadingReminderUiEvent = when (event) {
        is ReadingReminderEvent.SetOn -> ReadingReminderUiEvent.OnToggleClick(event.isOn)

        is ReadingReminderEvent.SetTime -> ReadingReminderUiEvent.OnTimeSelected(
            hour = event.time.hour,
            minute = event.time.minute,
        )

        ReadingReminderEvent.OpenSettings -> ReadingReminderUiEvent.OnOpenSettingsClick

        ReadingReminderEvent.Resume -> ReadingReminderUiEvent.OnResume

        ReadingReminderEvent.Dismiss -> ReadingReminderUiEvent.OnDismiss
    }

    fun mapAction(action: ReadingReminderUiAction): ReadingReminderAction = when (action) {
        ReadingReminderUiAction.OpenNotificationSettings -> ReadingReminderAction.OpenSettings
    }
}
