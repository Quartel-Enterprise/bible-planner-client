package com.quare.bibleplanner.core.books.presentation.search

// Why: each screen that searches books by voice reports its own events, so the dashboards tell the screens apart.
data class BookVoiceSearchAnalytics(
    val cancelledEventName: String,
    val failedEventName: String,
    val microphoneSelectedEventName: String,
    val microphoneMenuDismissedEventName: String,
)
