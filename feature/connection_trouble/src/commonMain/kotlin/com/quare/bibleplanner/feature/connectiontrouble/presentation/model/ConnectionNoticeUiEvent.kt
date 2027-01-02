package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ConnectionNoticeUiEvent : UiEvent {
    // Why: a screen that already tells the failure hides the notice, which then waits for the person to leave it.
    data class OnFailureScreenChange(
        val isShown: Boolean,
    ) : ConnectionNoticeUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnLoginClick : ConnectionNoticeUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.SESSION_LOST_LOGIN_CLICKED,
            params = emptyMap(),
        )
    }

    data object OnUnderstandClick : ConnectionNoticeUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(AnalyticsEventNames.CONNECTION_TROUBLE_OPENED),
        )
    }
}
