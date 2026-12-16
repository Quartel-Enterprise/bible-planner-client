package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.android.designsystem.search.VoiceSearchEvents
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

// Why: the shared voice search pieces report to the Books tab through its own events.
internal class BooksVoiceSearchEvents(
    private val onEvent: (BooksUiEvent) -> Unit,
) : VoiceSearchEvents {
    override fun onTranscript(transcript: String) {
        onEvent(BooksUiEvent.OnVoiceSearchTranscript(transcript))
    }

    override fun onResult(transcript: String) {
        onEvent(BooksUiEvent.OnVoiceSearchResult(transcript))
    }

    override fun onFailure(failure: BookVoiceSearchFailure) {
        onEvent(BooksUiEvent.OnVoiceSearchFailure(failure))
    }

    override fun onInterrupted() {
        onEvent(BooksUiEvent.OnVoiceSearchInterrupted)
    }

    override fun onCancel() {
        onEvent(BooksUiEvent.OnVoiceSearchCancel)
    }

    override fun onRetry() {
        onEvent(BooksUiEvent.OnVoiceSearchRetry)
    }

    override fun onMicrophoneDeniedDismiss() {
        onEvent(BooksUiEvent.OnMicrophoneDeniedDismiss)
    }

    override fun onMicrophoneSettingsClick() {
        onEvent(BooksUiEvent.OnMicrophoneSettingsClick)
    }
}
