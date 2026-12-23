package com.quare.bibleplanner.core.watch.presentation.connect

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchConnectUiEvent {
    val analytics: EventAnalytics

    data object OnConnectClick : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.WATCH_LINK_STARTED)
    }

    data object OnUseCodeClick : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.WATCH_LINK_STARTED)
    }

    data object OnRetryClick : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.WATCH_LINK_STARTED)
    }

    data object OnLogInOnPhoneClick : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.OPEN_ON_PHONE_CLICKED)
    }

    data object OnInstallOnPhoneClick : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.OPEN_ON_PHONE_CLICKED)
    }

    data object OnBack : WatchConnectUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.WATCH_LINK_DISMISSED)
    }
}
