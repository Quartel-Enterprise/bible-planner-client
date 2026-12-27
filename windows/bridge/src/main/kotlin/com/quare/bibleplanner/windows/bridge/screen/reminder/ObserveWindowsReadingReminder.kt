package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/*
 * Why: the other platforms ask for the permission again when the app comes back to the foreground. Here the window
 * stays in it behind Windows' settings, and the app says when the answer changed.
 */
internal class ObserveWindowsReadingReminder(
    private val observeReadingReminderSettings: ObserveReadingReminderSettings,
    private val permission: WindowsNotificationPermission,
) : ObserveActiveReadingReminder {
    override fun invoke(): Flow<ReadingReminderSettingsModel> = combine(
        observeReadingReminderSettings(),
        permission.status.filterNotNull(),
    ) { settings, status -> settings.copy(isEnabled = settings.isReminding(status)) }.distinctUntilChanged()
}
