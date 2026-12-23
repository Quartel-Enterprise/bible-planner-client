package com.quare.bibleplanner.core.watch.presentation.chapter

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchChapterUiEvent {
    val analytics: EventAnalytics

    data object OnRetryClick : WatchChapterUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READ_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to "watch_chapter"),
        )
    }
}
