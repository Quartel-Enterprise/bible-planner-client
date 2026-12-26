package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LogoutEvent {
    @Serializable
    @SerialName("confirm")
    data object Confirm : LogoutEvent

    @Serializable
    @SerialName("confirmUnsynced")
    data object ConfirmUnsynced : LogoutEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : LogoutEvent
}
