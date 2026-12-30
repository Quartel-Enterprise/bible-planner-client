package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination

sealed interface WatchListeningUiEvent {
    val analytics: EventAnalytics

    data object OnConnectHeadphonesClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("headphones")
    }

    data object OnUseSpeakerClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("speaker")
    }

    data object OnPlayPauseClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
        )
    }

    data object OnPreviousVerseClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("previous_verse")
    }

    data object OnNextVerseClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("next_verse")
    }

    data object OnNextChapterClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("next_chapter")
    }

    data object OnOutputClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createOutputAnalytics("picker")
    }

    data object OnRetryClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics("retry")
    }

    data object OnSpeedClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_SPEED_CHANGED,
        )
    }

    data object OnSleepTimerClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_SLEEP_TIMER_SET,
        )
    }

    data class OnAutoNextToggle(
        val isEnabled: Boolean,
    ) : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_AUTO_NEXT_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data class OnWordHighlightToggle(
        val isEnabled: Boolean,
    ) : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_WORD_HIGHLIGHT_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data object OnStopClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_STOPPED,
            params = mapOf(AnalyticsParams.SURFACE to PLAYER_SURFACE),
        )
    }

    data object OnMarkAsReadClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_READ_TOGGLED,
                AnalyticsEventNames.BOOK_READ_TOGGLED,
            ),
        )
    }

    data object OnDismissClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_FINISH_OFFER_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnOpenOnPhoneClick : WatchListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.OPEN_ON_PHONE_CLICKED,
            params = mapOf(AnalyticsParams.DESTINATION to PhoneDestination.PRO.analyticsValue),
        )
    }
}

internal const val PLAYER_SURFACE = "watch_player"

private fun createControlAnalytics(control: String): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
    params = mapOf(
        AnalyticsParams.CONTROL to control,
        AnalyticsParams.SURFACE to PLAYER_SURFACE,
    ),
)

private fun createOutputAnalytics(output: String): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.WATCH_AUDIO_OUTPUT_CLICKED,
    params = mapOf(AnalyticsParams.OUTPUT to output),
)
