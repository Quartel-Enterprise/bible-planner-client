package com.quare.bibleplanner.core.watch.presentation.nowplaying

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface WatchNowPlayingUiEvent {
    val analytics: EventAnalytics

    data object OnClick : WatchNowPlayingUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_LISTENING_PLAYER_OPENED,
                AnalyticsEventNames.EPISODE_MINI_PLAYER_CLICKED,
            ),
        )
    }

    // Why: the watch face, the recents and the system's media controls ask for it, and the player logs its own screen_view.
    data object OnSystemRequest : WatchNowPlayingUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
