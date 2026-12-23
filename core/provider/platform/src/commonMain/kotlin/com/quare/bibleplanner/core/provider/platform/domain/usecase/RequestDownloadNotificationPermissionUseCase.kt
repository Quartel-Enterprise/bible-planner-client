package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.NotificationPermissionNavRoute
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionRequester

class RequestDownloadNotificationPermissionUseCase(
    private val notificationPermissionRequester: NotificationPermissionRequester,
    private val requestNotificationPermission: RequestNotificationPermission,
    private val navigator: Navigator,
) : RequestDownloadNotificationPermission {
    override suspend fun invoke() {
        if (!notificationPermissionRequester.canPrompt()) return
        if (requestNotificationPermission() == NotificationPermissionPromptResult.PERMANENTLY_DENIED) {
            navigator.navigate(NotificationPermissionNavRoute)
        }
    }
}
