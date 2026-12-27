package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface WatchEvent {
    @Serializable
    @SerialName("changeCode")
    data class ChangeCode(
        val text: String,
    ) : WatchEvent

    @Serializable
    @SerialName("connect")
    data object Connect : WatchEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : WatchEvent
}
