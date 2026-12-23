package com.quare.bibleplanner.core.readingreminder.domain.model

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.datetime.LocalTime

data class ReadingReminderSettingsModel(
    val isEnabled: Boolean,
    val time: LocalTime,
) {
    /*
     * Why: a reminder left on with notifications off reminds of nothing, so every screen shows it off while the choice
     * is kept for when they come back.
     */
    fun isReminding(permissionStatus: NotificationPermissionStatus): Boolean =
        isEnabled && permissionStatus == NotificationPermissionStatus.GRANTED
}
