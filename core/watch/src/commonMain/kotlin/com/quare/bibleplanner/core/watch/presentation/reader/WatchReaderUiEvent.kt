package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

internal const val READER_SOURCE = "watch_reader"

sealed interface WatchReaderUiEvent {
    val analytics: EventAnalytics

    data object OnReadToggle : WatchReaderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_READ_TOGGLED,
                AnalyticsEventNames.BOOK_READ_TOGGLED,
            ),
        )
    }

    data object OnListenClick : WatchReaderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
        )
    }

    data object OnNextClick : WatchReaderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.READING_SUGGESTION_CLICKED,
        )
    }

    data object OnRetryClick : WatchReaderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.READ_RETRY_CLICKED)
    }

    data object OnVersionClick : WatchReaderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_MANAGE_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to READER_SOURCE),
        )
    }
}
