package com.quare.bibleplanner.android.feature.episodes

import com.quare.bibleplanner.android.designsystem.search.VoiceSearchEvents
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent

// Why: the shared voice search pieces report to the Episodes tab through its own events.
internal class EpisodesVoiceSearchEvents(
    private val onEvent: (EpisodesUiEvent) -> Unit,
) : VoiceSearchEvents {
    override fun onTranscript(transcript: String) {
        onEvent(EpisodesUiEvent.OnVoiceSearchTranscript(transcript))
    }

    override fun onResult(transcript: String) {
        onEvent(EpisodesUiEvent.OnVoiceSearchResult(transcript))
    }

    override fun onFailure(failure: BookVoiceSearchFailure) {
        onEvent(EpisodesUiEvent.OnVoiceSearchFailure(failure))
    }

    override fun onInterrupted() {
        onEvent(EpisodesUiEvent.OnVoiceSearchInterrupted)
    }

    override fun onCancel() {
        onEvent(EpisodesUiEvent.OnVoiceSearchCancel)
    }

    override fun onRetry() {
        onEvent(EpisodesUiEvent.OnVoiceSearchRetry)
    }

    override fun onMicrophoneDeniedDismiss() {
        onEvent(EpisodesUiEvent.OnMicrophoneDeniedDismiss)
    }

    override fun onMicrophoneSettingsClick() {
        onEvent(EpisodesUiEvent.OnMicrophoneSettingsClick)
    }
}
