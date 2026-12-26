package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DeleteAccountEvent {
    @Serializable
    @SerialName("changeText")
    data class ChangeText(
        val text: String,
    ) : DeleteAccountEvent

    @Serializable
    @SerialName("confirm")
    data object Confirm : DeleteAccountEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : DeleteAccountEvent
}
