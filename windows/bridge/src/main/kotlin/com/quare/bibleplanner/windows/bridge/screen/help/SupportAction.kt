package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: url is a mailto one, with the message already in it.
@Serializable
internal sealed interface SupportAction {
    @Serializable
    @SerialName("write")
    data class Write(
        val url: String,
    ) : SupportAction

    @Serializable
    @SerialName("copy")
    data class Copy(
        val text: String,
    ) : SupportAction
}
