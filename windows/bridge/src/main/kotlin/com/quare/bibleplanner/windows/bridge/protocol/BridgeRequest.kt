package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// Why: the app picks the id of each screen it opens, so two screens of the same name never share a ViewModel.
@Serializable
internal sealed interface BridgeRequest {
    @Serializable
    @SerialName("open")
    data class Open(
        val id: Int,
        val screen: String,
    ) : BridgeRequest

    @Serializable
    @SerialName("send")
    data class Send(
        val id: Int,
        val event: JsonElement,
    ) : BridgeRequest

    @Serializable
    @SerialName("close")
    data class Close(
        val id: Int,
    ) : BridgeRequest

    @Serializable
    @SerialName("foreground")
    data class Foreground(
        val isForeground: Boolean,
    ) : BridgeRequest
}
