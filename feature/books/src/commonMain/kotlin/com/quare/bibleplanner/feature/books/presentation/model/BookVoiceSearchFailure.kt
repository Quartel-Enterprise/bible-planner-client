package com.quare.bibleplanner.feature.books.presentation.model

// Why: key is the one name both the analytics reason and the web bridge use for each failure.
enum class BookVoiceSearchFailure(
    val key: String,
) {
    NotUnderstood("not_understood"),
    MicrophoneDenied("microphone_denied"),
    Unavailable("unavailable"),
}
