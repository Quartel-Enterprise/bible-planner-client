package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearch
import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearchAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

// Why: the Books tab's voice search, reporting the Episodes tab's events; a type of its own, so each tab gets its own.
internal class EpisodesVoiceSearch(
    booksRepository: BooksRepository,
    trackEvent: TrackEvent,
) : BookVoiceSearch(
        booksRepository = booksRepository,
        trackEvent = trackEvent,
        analytics = BookVoiceSearchAnalytics(
            cancelledEventName = AnalyticsEventNames.EPISODES_VOICE_SEARCH_CANCELLED,
            failedEventName = AnalyticsEventNames.EPISODES_VOICE_SEARCH_FAILED,
            microphoneSelectedEventName = AnalyticsEventNames.EPISODES_MICROPHONE_SELECTED,
            microphoneMenuDismissedEventName = AnalyticsEventNames.EPISODES_MICROPHONE_MENU_DISMISSED,
        ),
    )
