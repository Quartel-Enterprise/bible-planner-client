package com.quare.bibleplanner.feature.connectwatch.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ConnectWatchUiEvent : UiEvent {
    data class OnCodeChange(
        val text: String,
    ) : ConnectWatchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnConnectClick : ConnectWatchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.WATCH_CONNECT_SUBMITTED,
                AnalyticsEventNames.WATCH_CONNECTED,
                AnalyticsEventNames.WATCH_CONNECT_FAILED,
            ),
        )
    }

    data object OnDismiss : ConnectWatchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.WATCH_CONNECT_DISMISSED,
            params = emptyMap(),
        )
    }
}
