package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.WatchScreen

internal class TrackWatchScreenUseCase(
    private val trackEvent: TrackEvent,
) : TrackWatchScreen {
    override fun invoke(screen: WatchScreen) {
        trackEvent(
            name = AnalyticsEventNames.SCREEN_VIEW,
            params = mapOf(
                AnalyticsParams.SCREEN_NAME to screen.screenName,
                AnalyticsParams.SCREEN_CLASS to SCREEN_CLASS_VALUE,
            ),
        )
    }

    private companion object {
        const val SCREEN_CLASS_VALUE = "screen"
    }
}
