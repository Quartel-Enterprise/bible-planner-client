package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ConfirmationEvent {
    @Serializable
    @SerialName("confirm")
    data object Confirm : ConfirmationEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : ConfirmationEvent
}
