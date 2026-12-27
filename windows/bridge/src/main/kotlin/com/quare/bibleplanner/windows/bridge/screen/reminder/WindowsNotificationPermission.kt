package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/*
 * Why: Windows never asks: an app's notifications are on until the person turns them off in its settings, and only the
 * app's own process can tell. Null until it does, right after it opens: who asks waits, instead of planning on a guess.
 */
internal class WindowsNotificationPermission : GetNotificationPermissionStatus {
    val status: StateFlow<NotificationPermissionStatus?>
        field = MutableStateFlow<NotificationPermissionStatus?>(null)

    fun setAllowed(isAllowed: Boolean) {
        status.value = if (isAllowed) NotificationPermissionStatus.GRANTED else NotificationPermissionStatus.BLOCKED
    }

    override suspend fun invoke(): NotificationPermissionStatus = status.filterNotNull().first()
}
