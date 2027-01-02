package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ConnectionTroubleEvent {
    @Serializable
    @SerialName("retry")
    data object Retry : ConnectionTroubleEvent

    @Serializable
    @SerialName("fix")
    data object Fix : ConnectionTroubleEvent

    @Serializable
    @SerialName("returnedFromFix")
    data object ReturnedFromFix : ConnectionTroubleEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ConnectionTroubleEvent
}
