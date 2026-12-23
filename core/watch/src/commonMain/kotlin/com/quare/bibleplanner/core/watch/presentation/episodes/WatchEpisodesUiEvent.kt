package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchEpisodesUiEvent {
    val analytics: EventAnalytics

    data object OnListenClick : WatchEpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
        )
    }

    // Why: the list it opens logs its own screen_view.
    data object OnAllEpisodesClick : WatchEpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnRetryClick : WatchEpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EPISODES_SOURCE),
        )
    }
}

internal const val EPISODES_SOURCE = "watch_episodes"
