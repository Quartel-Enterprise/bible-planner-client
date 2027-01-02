package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ConnectionNoticeUiEvent : UiEvent {
    data object OnUnderstandClick : ConnectionNoticeUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(AnalyticsEventNames.CONNECTION_TROUBLE_OPENED),
        )
    }
}
