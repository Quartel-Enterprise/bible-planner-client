package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveActiveReadingReminderUseCase(
    private val observeReadingReminderSettings: ObserveReadingReminderSettings,
    private val getNotificationPermissionStatus: GetNotificationPermissionStatus,
    private val appForegroundStateHolder: AppForegroundStateHolder,
) : ObserveActiveReadingReminder {
    // Why: no platform tells when notifications are turned off, which is done outside the app, so it asks on return.
    override fun invoke(): Flow<ReadingReminderSettingsModel> = combine(
        observeReadingReminderSettings(),
        appForegroundStateHolder.isForeground,
    ) { settings, _ ->
        settings.copy(isEnabled = settings.isReminding(getNotificationPermissionStatus()))
    }.distinctUntilChanged()
}
