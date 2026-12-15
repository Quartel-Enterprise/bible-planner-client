package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface EpisodeLinkUiEvent : UiEvent {
    data object OnProClick : EpisodeLinkUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.EPISODE_LOCKED)
    }

    data object OnRetryClick : EpisodeLinkUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the player it opens tracks the episode it plays.
    data object OnIntroClick : EpisodeLinkUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
