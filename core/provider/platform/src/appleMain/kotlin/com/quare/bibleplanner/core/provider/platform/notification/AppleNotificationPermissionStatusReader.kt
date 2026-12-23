package com.quare.bibleplanner.core.provider.platform.notification

import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNUserNotificationCenter

internal class AppleNotificationPermissionStatusReader : GetNotificationPermissionStatus {
    override suspend fun invoke(): NotificationPermissionStatus =
        when (UNUserNotificationCenter.currentNotificationCenter().loadAuthorizationStatus()) {
            UNAuthorizationStatusNotDetermined -> NotificationPermissionStatus.CAN_ASK
            UNAuthorizationStatusDenied -> NotificationPermissionStatus.BLOCKED
            else -> NotificationPermissionStatus.GRANTED
        }
}
