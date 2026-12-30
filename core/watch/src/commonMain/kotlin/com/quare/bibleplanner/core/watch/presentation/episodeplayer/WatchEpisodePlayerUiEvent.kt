package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination

sealed interface WatchEpisodePlayerUiEvent {
    val analytics: EventAnalytics

    data object OnConnectHeadphonesClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("headphones")
    }

    data object OnUseSpeakerClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("speaker")
    }

    data object OnPlayPauseClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
        )
    }

    data object OnSkipBackwardClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("skip_backward")
    }

    data object OnSkipForwardClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("skip_forward")
    }

    data object OnOutputClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("picker")
    }

    data object OnRetryClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("retry")
    }

    data object OnSpeedClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED,
        )
    }

    data object OnSleepTimerClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SLEEP_TIMER_SET,
        )
    }

    data class OnCaptionToggle(
        val isEnabled: Boolean,
    ) : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SUBTITLES_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data object OnCompletedToggle : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_LISTENED_TOGGLED,
        )
    }

    data object OnReadChapterClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED,
        )
    }

    data object OnNextClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED,
        )
    }

    data object OnCountdownCancelClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_COUNTDOWN_CANCELLED,
            params = emptyMap(),
        )
    }

    data object OnDismissClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_CLOSED,
            params = emptyMap(),
        )
    }

    data object OnOpenOnPhoneClick : WatchEpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.OPEN_ON_PHONE_CLICKED,
            params = mapOf(AnalyticsParams.DESTINATION to PhoneDestination.PRO.analyticsValue),
        )
    }
}

private fun createControlAnalytics(control: String): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
    params = mapOf(AnalyticsParams.CONTROL to control),
)

private fun createOutputAnalytics(output: String): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.WATCH_AUDIO_OUTPUT_CLICKED,
    params = mapOf(AnalyticsParams.OUTPUT to output),
)
