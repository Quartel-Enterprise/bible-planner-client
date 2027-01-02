package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/*
 * Why: the app picks the id of each screen it opens, so two screens of the same name never share a ViewModel.
 * route is the id the navigation screen gave the entry of the back stack the screen draws, null for a screen of none.
 */
@Serializable
internal sealed interface BridgeRequest {
    @Serializable
    @SerialName("open")
    data class Open(
        val id: Int,
        val screen: String,
        val route: Int?,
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

    // Why: a window behind the browser is still in the foreground, and what was paid for there shows on the way back.
    @Serializable
    @SerialName("returned")
    data object Returned : BridgeRequest

    // Why: the app's own failures, which only this process has where to report.
    @Serializable
    @SerialName("appFailure")
    data class AppFailure(
        val name: String,
        val message: String,
        val frames: List<AppFailureFrame>,
    ) : BridgeRequest
}
