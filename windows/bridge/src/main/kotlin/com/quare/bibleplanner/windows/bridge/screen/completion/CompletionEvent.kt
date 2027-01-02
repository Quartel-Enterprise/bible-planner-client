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

    // Why: only the dialog offers the reminder too.
    @Serializable
    @SerialName("acceptReminder")
    data object AcceptReminder : CompletionEvent

    @Serializable
    @SerialName("declineReminder")
    data object DeclineReminder : CompletionEvent

    @Serializable
    @SerialName("close")
    data object Close : CompletionEvent
}
