package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodesUiAction {
    data object ShowPlaybackFailure : EpisodesUiAction

    /*
     * Why: the platform asks for the microphone if it must, listens, and reports back through the voice search events,
     * as on the Books tab. languageTag is the app language, the one the book names are shown in; microphoneId is the
     * input picked on this device, if any.
     */
    data class StartVoiceRecognition(
        val languageTag: String,
        val microphoneId: String?,
    ) : EpisodesUiAction

    data object StopVoiceRecognition : EpisodesUiAction

    data object OpenMicrophoneSettings : EpisodesUiAction
}
