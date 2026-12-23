package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

private const val EPISODE_LIST_SOURCE = "watch_episode_list"

sealed interface WatchEpisodeListUiEvent {
    val analytics: EventAnalytics

    data class OnEpisodeClick(
        val bookId: BookId,
        val row: WatchEpisodeRowModel,
    ) : WatchEpisodeListUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to row.number,
                AnalyticsParams.IS_LOCKED to (row.status == WatchEpisodeRowStatus.LOCKED),
                AnalyticsParams.SOURCE to EPISODE_LIST_SOURCE,
            ),
        )
    }

    data object OnRetryClick : WatchEpisodeListUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EPISODE_LIST_SOURCE),
        )
    }
}
