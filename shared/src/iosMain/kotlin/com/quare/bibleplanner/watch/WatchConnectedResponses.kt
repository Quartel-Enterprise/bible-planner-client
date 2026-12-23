package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.notification.NotificationAnalyticsType
import org.koin.mp.KoinPlatform
import platform.UserNotifications.UNNotificationResponse

// Why: a tap on the notice only opens the app, which iOS does by itself.
object WatchConnectedResponses {
    fun isWatchConnected(response: UNNotificationResponse): Boolean =
        response.notification.request.identifier == IosWatchConnectedNotifier.NOTIFICATION_ID

    fun handle() {
        KoinPlatform.getKoinOrNull()?.get<TrackEvent>()?.invoke(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to NotificationAnalyticsType.WATCH_CONNECTED),
        )
    }
}
