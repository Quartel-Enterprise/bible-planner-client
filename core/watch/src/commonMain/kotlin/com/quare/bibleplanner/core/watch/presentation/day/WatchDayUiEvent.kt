package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchDayUiEvent {
    val analytics: EventAnalytics

    data class OnPassageReadToggle(
        val row: WatchDayPassageModel,
    ) : WatchDayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_READ_TOGGLED,
                AnalyticsEventNames.BOOK_READ_TOGGLED,
            ),
        )
    }

    data class OnPassageClick(
        val row: WatchDayPassageModel,
    ) : WatchDayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.CHAPTER_CLICKED)
    }
}
