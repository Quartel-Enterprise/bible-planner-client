package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface EpisodeSeriesUiEvent : UiEvent {
    // Why: whether the episode is locked, and whether it starts or toggles, is only known to the ViewModel.
    data class OnEpisodeClick(
        val episodeNumber: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    data object OnContinueClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    // Why: the book comes from the route, which only the ViewModel holds.
    data object OnBackClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_BACK_CLICKED,
        )
    }

    // Why: the close button of the series open in the panel beside the Episodes tab.
    data object OnCloseClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_BACK_CLICKED,
        )
    }

    data object OnRetryClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EpisodeAnalyticsSources.EPISODE_SERIES),
        )
    }
}
