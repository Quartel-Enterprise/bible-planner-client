package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ConnectionTroubleUiEvent : UiEvent {
    data object OnRetryClick : ConnectionTroubleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(AnalyticsEventNames.CONNECTION_RETRY_CLICKED),
        )
    }

    data object OnFixClick : ConnectionTroubleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(AnalyticsEventNames.CONNECTION_FIX_CLICKED),
        )
    }

    // Why: coming back from the settings is no click, and the one that went there is tracked already.
    data object OnReturnFromFix : ConnectionTroubleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnDismiss : ConnectionTroubleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CONNECTION_TROUBLE_DISMISSED,
            params = emptyMap(),
        )
    }
}
