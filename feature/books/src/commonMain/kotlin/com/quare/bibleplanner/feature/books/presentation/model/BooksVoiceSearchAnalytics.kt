package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearchAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames

internal val booksVoiceSearchAnalytics = BookVoiceSearchAnalytics(
    cancelledEventName = AnalyticsEventNames.BOOKS_VOICE_SEARCH_CANCELLED,
    failedEventName = AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED,
    microphoneSelectedEventName = AnalyticsEventNames.BOOKS_MICROPHONE_SELECTED,
    microphoneMenuDismissedEventName = AnalyticsEventNames.BOOKS_MICROPHONE_MENU_DISMISSED,
)
