package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal sealed interface BridgeMessage {
    @Serializable
    @SerialName("ready")
    data object Ready : BridgeMessage

    @Serializable
    @SerialName("state")
    data class State(
        val id: Int,
        val state: JsonElement,
    ) : BridgeMessage

    // Why: something that happens once (a notice, a focus to drop), which a state would show again.
    @Serializable
    @SerialName("action")
    data class Action(
        val id: Int,
        val action: JsonElement,
    ) : BridgeMessage

    // Why: id is null when the line itself couldn't be read, so no screen can be named.
    @Serializable
    @SerialName("failure")
    data class Failure(
        val id: Int?,
        val message: String,
    ) : BridgeMessage
}
