package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: Windows never asks: an app's notifications are on until the person turns them off in its settings, and only the
 * app's own process can tell. Allowed until it does, so a reminder left on is planned from the start.
 */
internal class WindowsNotificationPermission : GetNotificationPermissionStatus {
    val status: StateFlow<NotificationPermissionStatus>
        field = MutableStateFlow(NotificationPermissionStatus.GRANTED)

    fun setAllowed(isAllowed: Boolean) {
        status.value = if (isAllowed) NotificationPermissionStatus.GRANTED else NotificationPermissionStatus.BLOCKED
    }

    override suspend fun invoke(): NotificationPermissionStatus = status.value
}
