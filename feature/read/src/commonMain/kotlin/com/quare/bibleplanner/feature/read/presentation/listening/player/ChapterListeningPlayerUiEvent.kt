package com.quare.bibleplanner.feature.read.presentation.listening.player

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningControl
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningSurface

sealed interface ChapterListeningPlayerUiEvent : UiEvent {
    data object OnPlayPauseClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
        )
    }

    data object OnPreviousVerseClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(ListeningControl.PREVIOUS_VERSE)
    }

    data object OnNextVerseClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(ListeningControl.NEXT_VERSE)
    }

    data object OnPreviousChapterClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(ListeningControl.PREVIOUS_CHAPTER)
    }

    data object OnNextChapterClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(ListeningControl.NEXT_CHAPTER)
    }

    // Why: a fraction of the chapter, as a slider gives it; the ViewModel maps it to a verse of the chapter playing.
    data class OnSeek(
        val fraction: Float,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(ListeningControl.SEEK)
    }

    // Why: a key's skip, back when negative; a held key repeats it many times, so only its first press counts.
    data class OnSkipBy(
        val seconds: Int,
        val isRepeat: Boolean,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = when {
            isRepeat -> EventAnalytics.NotTracked
            seconds < 0 -> createControlAnalytics(ListeningControl.SKIP_BACKWARD)
            else -> createControlAnalytics(ListeningControl.SKIP_FORWARD)
        }
    }

    data class OnSpeedClick(
        val speed: Float,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_SPEED_CHANGED,
            params = mapOf(AnalyticsParams.SPEED to speed.toDouble()),
        )
    }

    data object OnUnavailableActionClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_LISTENING_SIGN_IN_CLICKED,
                AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
            ),
        )
    }

    data class OnSleepTimerClick(
        val option: ListeningSleepTimerOption,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_SLEEP_TIMER_SET,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
    }

    data class OnAutoNextToggle(
        val isEnabled: Boolean,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_AUTO_NEXT_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data class OnWordHighlightToggle(
        val isEnabled: Boolean,
    ) : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_WORD_HIGHLIGHT_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data object OnUnlockClick : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_UNLOCK_CLICKED,
        )
    }

    // Why: manual, because the player embedded in the reader's side panel has nothing to close.
    data object OnDismiss : ChapterListeningPlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_PLAYER_CLOSED,
        )
    }
}

private fun createControlAnalytics(control: ListeningControl): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
    params = mapOf(
        AnalyticsParams.CONTROL to control.key,
        AnalyticsParams.SURFACE to ListeningSurface.PLAYER.key,
    ),
)
