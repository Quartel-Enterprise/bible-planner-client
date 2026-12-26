package com.quare.bibleplanner.windows.bridge.screen.completion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CompletionEvent {
    @Serializable
    @SerialName("openStudy")
    data object OpenStudy : CompletionEvent

    // Why: only the dialog offers it.
    @Serializable
    @SerialName("neverShowAgain")
    data object NeverShowAgain : CompletionEvent

    @Serializable
    @SerialName("close")
    data object Close : CompletionEvent
}
