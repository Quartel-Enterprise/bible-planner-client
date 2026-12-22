package com.quare.bibleplanner.feature.mobileapp.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore

sealed interface MobileAppUiEvent : UiEvent {
    data class StoreClick(
        val store: RatingStore,
    ) : MobileAppUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.MOBILE_APP_STORE_CLICKED,
            params = mapOf(AnalyticsParams.STORE to store.name.lowercase()),
        )
    }

    data object Dismiss : MobileAppUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.MOBILE_APP_DISMISSED,
            params = emptyMap(),
        )
    }
}
