package com.quare.bibleplanner.feature.books.presentation.model

internal fun BookVoiceSearchFailure.toAnalyticsValue(): String = when (this) {
    BookVoiceSearchFailure.NotUnderstood -> "not_understood"
    BookVoiceSearchFailure.MicrophoneDenied -> "microphone_denied"
    BookVoiceSearchFailure.Unavailable -> "unavailable"
}
