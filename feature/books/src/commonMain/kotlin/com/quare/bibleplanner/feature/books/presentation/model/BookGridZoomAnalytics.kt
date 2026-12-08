package com.quare.bibleplanner.feature.books.presentation.model

internal fun BookGridZoomSource.toAnalyticsValue(): String = when (this) {
    BookGridZoomSource.Pinch -> "pinch"
    BookGridZoomSource.Keyboard -> "keyboard"
}
