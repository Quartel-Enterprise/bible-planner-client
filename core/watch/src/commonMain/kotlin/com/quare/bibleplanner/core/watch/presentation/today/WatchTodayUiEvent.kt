package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchTodayUiEvent {
    val analytics: EventAnalytics

    data object OnMarkAsReadClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.DAY_READ_TOGGLED)
    }

    data object OnDayClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.DAY_CARD_CLICKED)
    }

    data object OnListenClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
        )
    }

    data object OnReadAheadClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
        )
    }

    data object OnReadClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
        )
    }

    data object OnOpenOnPhoneClick : WatchTodayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.OPEN_ON_PHONE_CLICKED)
    }
}
