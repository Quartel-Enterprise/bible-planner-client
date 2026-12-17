package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.core.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder

sealed interface BooksUiEvent : UiEvent {
    data class OnSearchQueryChange(
        val query: String,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_SEARCH_USED,
        )
    }

    data class OnSearchSuggestionClick(
        val suggestion: BookSearchSuggestionModel,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_SEARCH_SUGGESTION_CLICKED,
            params = mapOf(AnalyticsParams.BOOK_ID to suggestion.id.name.lowercase()),
        )
    }

    data class OnPassageClick(
        val passage: BookPassageModel,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_SEARCH_PASSAGE_OPENED,
        )
    }

    // Why: the keyboard's search key opens the first passage, so it is tracked as that passage being opened.
    data object OnSearchSubmit : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_SEARCH_PASSAGE_OPENED,
        )
    }

    data object OnVoiceSearchClick : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED,
            params = emptyMap(),
        )
    }

    data object OnVoiceSearchRetry : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_VOICE_SEARCH_RETRIED,
            params = emptyMap(),
        )
    }

    data class OnVoiceSearchTranscript(
        val transcript: String,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnVoiceSearchResult(
        val transcript: String,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_RECOGNIZED,
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED,
            ),
        )
    }

    data class OnVoiceSearchFailure(
        val failure: BookVoiceSearchFailure,
    ) : BooksUiEvent {
        // Why: a failure the recognizer delivers after Cancel changes nothing, so only the ViewModel knows to track it.
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED,
        )
    }

    // Why: a cancel that lands after the sheet already closed (a late swipe on iOS) is not the person giving up.
    data object OnVoiceSearchCancel : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_VOICE_SEARCH_CANCELLED,
        )
    }

    // Why: the platform lost its recognizer (the screen was recreated); the person didn't cancel anything.
    data object OnVoiceSearchInterrupted : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: only the platforms that can listen on a chosen input report them, once the microphone is allowed.
    data class OnMicrophonesAvailable(
        val microphones: List<BookMicrophone>,
        val defaultMicrophoneId: String?,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the picked input couldn't be captured, so this session listens on the default one and the picker says so.
    data object OnPickedMicrophoneUnavailable : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnMicrophoneSelect(
        val microphoneId: String,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_MICROPHONE_SELECTED,
        )
    }

    data object OnMicrophoneMenuOpen : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_MICROPHONE_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneMenuDismiss : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_MICROPHONE_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneSettingsClick : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_MICROPHONE_SETTINGS_OPENED,
            params = emptyMap(),
        )
    }

    data object OnMicrophoneDeniedDismiss : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_MICROPHONE_DENIED_DISMISSED,
            params = emptyMap(),
        )
    }

    data class OnTestamentSelect(
        val testamentFilter: BookTestamentFilter,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.TESTAMENT_SWITCHED,
        )
    }

    data object OnToggleTestamentMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_TESTAMENT_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnDismissTestamentMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_TESTAMENT_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    data class OnBookClick(
        val book: BookPresentationModel,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOK_CLICKED,
            params = mapOf(AnalyticsParams.BOOK_ID to book.id.name.lowercase()),
        )
    }

    data class OnToggleFilter(
        val filterType: BookFilterType,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_FILTER_TOGGLED,
        )
    }

    data class OnToggleFavorite(
        val bookId: BookId,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
        )
    }

    data object OnToggleFilterMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_FILTER_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnToggleSortMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_SORT_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data class OnSortOrderSelect(
        val sortOrder: NameSortOrder,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_SORT_CHANGED,
        )
    }

    data object OnDismissSortMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_SORT_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnDismissFilterMenu : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_FILTER_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnClearSearch : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_SEARCH_CLEARED,
            params = emptyMap(),
        )
    }

    data class OnLayoutFormatSelect(
        val layoutFormat: BookLayoutFormat,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOKS_LAYOUT_CHANGED,
            params = mapOf(
                AnalyticsParams.LAYOUT to layoutFormat.toAnalyticsValue(),
                AnalyticsParams.SOURCE to "selector",
            ),
        )
    }

    // Why: a pinch or shortcut past the last density, or on the list, changes nothing, so only the ViewModel can tell.
    data class OnGridZoom(
        val zoom: BookGridZoom,
        val source: BookGridZoomSource,
    ) : BooksUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOKS_LAYOUT_CHANGED,
        )
    }
}
