package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult

fun interface RequestNotificationPermission {
    suspend operator fun invoke(): NotificationPermissionPromptResult
}
