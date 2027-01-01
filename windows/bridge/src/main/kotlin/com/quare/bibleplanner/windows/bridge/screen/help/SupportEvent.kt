package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SupportEvent {
    @Serializable
    @SerialName("write")
    data object Write : SupportEvent

    @Serializable
    @SerialName("whatsApp")
    data object WhatsApp : SupportEvent

    @Serializable
    @SerialName("copy")
    data object Copy : SupportEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : SupportEvent
}
