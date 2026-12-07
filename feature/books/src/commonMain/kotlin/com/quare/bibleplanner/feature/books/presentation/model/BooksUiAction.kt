package com.quare.bibleplanner.feature.books.presentation.model

sealed interface BooksUiAction {
    data object ScrollToTop : BooksUiAction

    // Why: the platform asks for the microphone if it must, listens, and reports back through the voice search events.
    data object StartVoiceRecognition : BooksUiAction

    data object StopVoiceRecognition : BooksUiAction

    data object OpenMicrophoneSettings : BooksUiAction
}
