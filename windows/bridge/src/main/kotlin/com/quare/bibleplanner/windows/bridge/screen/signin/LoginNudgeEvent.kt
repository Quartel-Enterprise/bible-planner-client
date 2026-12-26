package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LoginNudgeEvent {
    @Serializable
    @SerialName("login")
    data object Login : LoginNudgeEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : LoginNudgeEvent

    @Serializable
    @SerialName("setDontShowAgain")
    data class SetDontShowAgain(
        val isOn: Boolean,
    ) : LoginNudgeEvent
}
