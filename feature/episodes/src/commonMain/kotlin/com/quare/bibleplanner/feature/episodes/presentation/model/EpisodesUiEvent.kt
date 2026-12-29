package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel

sealed interface EpisodesUiEvent : UiEvent {
    data class OnSearchQueryChange(
        val query: String,
    ) : EpisodesUiEvent {
        // Why: tracked once the typing stops, not on every keystroke.
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_SEARCH_USED,
        )
    }

    data class OnSearchSuggestionClick(
        val suggestion: SearchSuggestionModel<BookId>,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_SEARCH_SUGGESTION_CLICKED,
            params = mapOf(AnalyticsParams.BOOK_ID to suggestion.id.name.lowercase()),
        )
    }

    // Why: the episode a reference points at plays, so the ViewModel tracks it with the lock it may hit.
    data class OnSearchEpisodeClick(
        val bookId: BookId,
        val episodeNumber: Int,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    // Why: the keyboard's search key plays the first episode a reference points at, tracked as that episode opening.
    data object OnSearchSubmit : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    data object OnVoiceSearchClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_VOICE_SEARCH_STARTED,
            params = emptyMap(),
        )
    }

    data object OnVoiceSearchRetry : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_VOICE_SEARCH_RETRIED,
            params = emptyMap(),
        )
    }

    data class OnVoiceSearchTranscript(
        val transcript: String,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnVoiceSearchResult(
        val transcript: String,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODES_VOICE_SEARCH_RECOGNIZED,
                AnalyticsEventNames.EPISODES_VOICE_SEARCH_FAILED,
            ),
        )
    }

    data class OnVoiceSearchFailure(
        val failure: BookVoiceSearchFailure,
    ) : EpisodesUiEvent {
        // Why: a failure the recognizer delivers after Cancel changes nothing, so only the ViewModel knows to track it.
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_VOICE_SEARCH_FAILED,
        )
    }

    // Why: a cancel that lands after the sheet already closed (a late swipe on iOS) is not the person giving up.
    data object OnVoiceSearchCancel : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_VOICE_SEARCH_CANCELLED,
        )
    }

    // Why: the platform lost its recognizer (the screen was recreated); the person didn't cancel anything.
    data object OnVoiceSearchInterrupted : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: only the platforms that can listen on a chosen input report them, once the microphone is allowed.
    data class OnMicrophonesAvailable(
        val microphones: List<BookMicrophone>,
        val defaultMicrophoneId: String?,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the picked input couldn't be captured, so this session listens on the default one and the picker says so.
    data object OnPickedMicrophoneUnavailable : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnMicrophoneSelect(
        val microphoneId: String,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_MICROPHONE_SELECTED,
        )
    }

    data object OnMicrophoneMenuOpen : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_MICROPHONE_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneMenuDismiss : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_MICROPHONE_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneSettingsClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_MICROPHONE_SETTINGS_OPENED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneDeniedDismiss : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_MICROPHONE_DENIED_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnSearchClear : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_SEARCH_CLEARED,
            params = emptyMap(),
        )
    }

    // Why: openBookId is the series open in the panel beside the list, which closes before another one opens.
    data class OnBookClick(
        val bookId: BookId,
        val openBookId: BookId?,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_SERIES_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODES_TAB,
            ),
        )
    }

    // Why: which episode continues is only known to the ViewModel, which also tracks the lock it may hit.
    data object OnContinueClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    // Why: the Pro episode the last series goes on with, tracked as the card's tap and then as the lock it hits.
    data object OnProContinuationClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    data object OnRetryClick : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EpisodeAnalyticsSources.EPISODES_TAB),
        )
    }

    data object OnToggleSortMenu : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_SORT_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnDismissSortMenu : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_SORT_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    // Why: picking the order already on turns it off, which the ViewModel doesn't track as a change.
    data class OnSortOrderSelect(
        val sortOrder: NameSortOrder,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_SORT_CHANGED,
        )
    }

    data object OnToggleFilterMenu : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_FILTER_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnDismissFilterMenu : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_FILTER_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    // Why: the ViewModel reports whether the filter ended on or off, which turning on another of its kind changes.
    data class OnToggleFilter(
        val filterType: EpisodeFilterType,
    ) : EpisodesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODES_FILTER_TOGGLED,
        )
    }
}
