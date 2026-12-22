package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface EpisodeMiniPlayerUiEvent : UiEvent {
    // Why: the episode, and whether a player screen opens or the tap plays and pauses, are only known to the ViewModel.
    data object OnClick : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_MINI_PLAYER_CLICKED,
        )
    }

    // Why: whether the tap plays, pauses, retries or replays is only known from the player's state.
    data object OnPlayPauseClick : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_MINI_PLAYER_CONTROL_CLICKED,
        )
    }

    // Why: the platform's player keeps its own volume (the web's), so the ViewModel only tracks that its sound came back.
    data object OnUnmuteClick : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to EpisodeMiniPlayerControl.UNMUTE),
        )
    }

    data object OnCloseClick : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_CLOSED,
            params = emptyMap(),
        )
    }

    // Why: where the video goes, a corner or docked at a side, is only known once the ViewModel resolves the drag.
    data class OnDragEnd(
        val drag: EpisodeMiniPlayerDragModel,
    ) : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_MINI_PLAYER_MOVED,
        )
    }

    // Why: the tab a docked video leaves brings it back to its corner.
    data object OnDockedTabClick : EpisodeMiniPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_UNDOCKED,
            params = emptyMap(),
        )
    }
}
