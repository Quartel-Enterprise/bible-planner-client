package com.quare.bibleplanner.android.designsystem.search

import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure

// Why: the voice search pieces are shared by the Books and Episodes tabs, each turning these into its own events.
interface VoiceSearchEvents {
    fun onTranscript(transcript: String)

    fun onResult(transcript: String)

    fun onFailure(failure: BookVoiceSearchFailure)

    fun onInterrupted()

    fun onCancel()

    fun onRetry()

    fun onMicrophoneDeniedDismiss()

    fun onMicrophoneSettingsClick()
}
