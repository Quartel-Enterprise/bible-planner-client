package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isMobile
import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderOfferRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ShouldOfferReadingReminder
import kotlinx.coroutines.flow.first

internal class ShouldOfferReadingReminderUseCase(
    private val platform: Platform,
    private val repository: ReadingReminderOfferRepository,
    private val observeReadingReminderSettings: ObserveReadingReminderSettings,
    private val getNotificationPermissionStatus: GetNotificationPermissionStatus,
) : ShouldOfferReadingReminder {
    override suspend fun invoke(): Boolean {
        if (!isOfferedHere() || repository.isAnswered()) return false
        val permissionStatus = getNotificationPermissionStatus()
        /*
         * Why: with notifications blocked, accepting could only lead to the system settings, away from the celebration.
         * Android can't tell a permission refused for good from one never asked until the app asks once more.
         */
        if (permissionStatus == NotificationPermissionStatus.BLOCKED) return false
        return !observeReadingReminderSettings().first().isReminding(permissionStatus)
    }

    private fun isOfferedHere(): Boolean = platform.isMobile() || platform == Platform.Desktop.Windows
}
