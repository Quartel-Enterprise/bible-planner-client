package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ConnectionTroubleAction {
    @Serializable
    @SerialName("openFix")
    data class OpenFix(
        val cause: ConnectionCause,
    ) : ConnectionTroubleAction
}
