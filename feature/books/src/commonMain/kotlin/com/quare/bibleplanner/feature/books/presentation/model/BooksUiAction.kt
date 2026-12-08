package com.quare.bibleplanner.feature.books.presentation.model

sealed interface BooksUiAction {
    data object ScrollToTop : BooksUiAction

    /*
     * Why: the platform asks for the microphone if it must, listens, and reports back through the voice search events.
     * languageTag is the app language ("en", "pt-BR", "es"), the one the book names are shown in. microphoneId is the
     * input the person picked on this device, if any; a platform that no longer has it listens on the default one.
     */
    data class StartVoiceRecognition(
        val languageTag: String,
        val microphoneId: String?,
    ) : BooksUiAction

    data object StopVoiceRecognition : BooksUiAction

    data object OpenMicrophoneSettings : BooksUiAction
}
