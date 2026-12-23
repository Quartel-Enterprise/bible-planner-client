package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionRequester

class RequestNotificationPermissionUseCase(
    private val notificationPermissionRequester: NotificationPermissionRequester,
    private val trackEvent: TrackEvent,
) : RequestNotificationPermission {
    override suspend fun invoke(): NotificationPermissionPromptResult {
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_PERMISSION_PROMPTED,
            params = mapOf(AnalyticsParams.IS_FIRST_TIME to true),
        )
        val result = notificationPermissionRequester.request()
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_PERMISSION_RESULT,
            params = mapOf(
                AnalyticsParams.IS_GRANTED to (result == NotificationPermissionPromptResult.GRANTED),
                AnalyticsParams.CAN_ASK_AGAIN to (result != NotificationPermissionPromptResult.PERMANENTLY_DENIED),
            ),
        )
        return result
    }
}
