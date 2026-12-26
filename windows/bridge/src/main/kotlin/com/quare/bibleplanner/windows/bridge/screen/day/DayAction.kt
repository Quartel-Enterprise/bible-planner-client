package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DayAction {
    // Why: key is the DayMessage name, which the app has the text of.
    @Serializable
    @SerialName("message")
    data class Message(
        val key: String,
    ) : DayAction

    // Why: a message the shared code already wrote.
    @Serializable
    @SerialName("text")
    data class Text(
        val text: String,
    ) : DayAction

    @Serializable
    @SerialName("clearFocus")
    data object ClearFocus : DayAction
}
