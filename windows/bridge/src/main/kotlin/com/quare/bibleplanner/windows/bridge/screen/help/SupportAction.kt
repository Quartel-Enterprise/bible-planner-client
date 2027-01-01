package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: each url has the message already in it: Write's is a mailto one, and WhatsApp's a page of wa.me.
@Serializable
internal sealed interface SupportAction {
    @Serializable
    @SerialName("write")
    data class Write(
        val url: String,
    ) : SupportAction

    @Serializable
    @SerialName("whatsApp")
    data class WhatsApp(
        val url: String,
    ) : SupportAction

    @Serializable
    @SerialName("copy")
    data class Copy(
        val text: String,
    ) : SupportAction
}
