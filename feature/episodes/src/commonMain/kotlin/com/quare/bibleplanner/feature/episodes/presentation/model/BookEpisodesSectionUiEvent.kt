package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface BookEpisodesSectionUiEvent : UiEvent {
    // Why: the book comes from the route, which only the ViewModel holds.
    data object OnCardClick : BookEpisodesSectionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_CLICKED,
        )
    }

    data object OnContinueClick : BookEpisodesSectionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }
}
