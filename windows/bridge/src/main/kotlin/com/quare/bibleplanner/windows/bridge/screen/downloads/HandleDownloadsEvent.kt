package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.notification.NotificationAnalyticsType

internal class HandleDownloadsEvent(
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) {
    operator fun invoke(event: DownloadsEvent) {
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to getAnalyticsType(event)),
        )
        navigator.navigateOrPopTo(
            when (event) {
                is DownloadsEvent.OpenVersions -> BibleVersionSelectorRoute
                is DownloadsEvent.OpenSeries -> EpisodeSeriesNavRoute(event.bookId.name)
            },
        )
    }

    private fun getAnalyticsType(event: DownloadsEvent): String = when (event) {
        is DownloadsEvent.OpenVersions -> if (event.isSuccess) {
            NotificationAnalyticsType.VERSION_DOWNLOAD_COMPLETE
        } else {
            NotificationAnalyticsType.VERSION_DOWNLOAD_ERROR
        }

        is DownloadsEvent.OpenSeries -> NotificationAnalyticsType.EPISODE_DOWNLOAD
    }
}
