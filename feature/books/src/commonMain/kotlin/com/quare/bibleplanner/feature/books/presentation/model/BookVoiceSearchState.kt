package com.quare.bibleplanner.feature.books.presentation.model

// Why: each platform runs its own speech recognizer, so the shared state only says which voice sheet to draw.
sealed interface BookVoiceSearchState {
    data object Hidden : BookVoiceSearchState

    data class Listening(
        val transcript: String,
    ) : BookVoiceSearchState

    data object NotUnderstood : BookVoiceSearchState

    data object MicrophoneDenied : BookVoiceSearchState
}
