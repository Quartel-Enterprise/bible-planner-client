package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AccountDetailsEvent {
    @Serializable
    @SerialName("toggleDevices")
    data object ToggleDevices : AccountDetailsEvent

    @Serializable
    @SerialName("renameDevice")
    data class RenameDevice(
        val id: String,
    ) : AccountDetailsEvent

    @Serializable
    @SerialName("signOutDevice")
    data class SignOutDevice(
        val id: String,
    ) : AccountDetailsEvent

    @Serializable
    @SerialName("logout")
    data object Logout : AccountDetailsEvent

    @Serializable
    @SerialName("close")
    data object Close : AccountDetailsEvent
}
