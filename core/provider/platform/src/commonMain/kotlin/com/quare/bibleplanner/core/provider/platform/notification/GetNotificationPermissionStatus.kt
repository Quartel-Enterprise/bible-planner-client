package com.quare.bibleplanner.core.provider.platform.notification

fun interface GetNotificationPermissionStatus {
    suspend operator fun invoke(): NotificationPermissionStatus
}
