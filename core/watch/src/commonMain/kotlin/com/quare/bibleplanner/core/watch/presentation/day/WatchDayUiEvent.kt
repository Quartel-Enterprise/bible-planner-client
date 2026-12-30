package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

internal const val DAY_SOURCE = "watch_day"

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

    data object OnVersionClick : WatchDayUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_MANAGE_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to DAY_SOURCE),
        )
    }
}
