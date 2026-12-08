package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface EpisodesUiEvent : UiEvent {
    data class OnSearchQueryChange(
        val query: String,
    ) : EpisodesUiEvent {
        // Why: tracked once the typing stops, not on every keystroke.
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_SEARCH_USED,
        )
    }

    data object OnSearchClear : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_SEARCH_CLEARED,
            params = emptyMap(),
        )
    }

    // Why: openBookId is the series open in the panel beside the list, which closes before another one opens.
    data class OnBookClick(
        val bookId: BookId,
        val openBookId: BookId?,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_SERIES_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODES_TAB,
            ),
        )
    }

    // Why: which episode continues is only known to the ViewModel, which also tracks the lock it may hit.
    data object OnContinueClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    data object OnRetryClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EpisodeAnalyticsSources.EPISODES_TAB),
        )
    }
}
