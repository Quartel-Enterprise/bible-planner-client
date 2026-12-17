package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearch
import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearchAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

// Why: the shared voice search, reporting the Books tab's events; a type of its own, so each tab gets its own.
internal class BooksVoiceSearch(
    booksRepository: BooksRepository,
    trackEvent: TrackEvent,
) : BookVoiceSearch(
        booksRepository = booksRepository,
        trackEvent = trackEvent,
        analytics = BookVoiceSearchAnalytics(
            cancelledEventName = AnalyticsEventNames.BOOKS_VOICE_SEARCH_CANCELLED,
            failedEventName = AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED,
            microphoneSelectedEventName = AnalyticsEventNames.BOOKS_MICROPHONE_SELECTED,
            microphoneMenuDismissedEventName = AnalyticsEventNames.BOOKS_MICROPHONE_MENU_DISMISSED,
        ),
    )
