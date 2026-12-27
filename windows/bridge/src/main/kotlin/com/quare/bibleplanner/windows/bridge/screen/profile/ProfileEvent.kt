package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ProfileEvent {
    @Serializable
    @SerialName("open")
    data class Open(
        val item: ProfileItem,
    ) : ProfileEvent

    @Serializable
    @SerialName("login")
    data object Login : ProfileEvent

    @Serializable
    @SerialName("logout")
    data object Logout : ProfileEvent

    @Serializable
    @SerialName("openAccount")
    data object OpenAccount : ProfileEvent

    @Serializable
    @SerialName("openSubscription")
    data object OpenSubscription : ProfileEvent

    @Serializable
    @SerialName("openPhoto")
    data object OpenPhoto : ProfileEvent

    @Serializable
    @SerialName("edit")
    data object Edit : ProfileEvent
}
