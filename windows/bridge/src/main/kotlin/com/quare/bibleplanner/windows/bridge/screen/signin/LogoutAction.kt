package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LogoutAction {
    @Serializable
    @SerialName("error")
    data object Failed : LogoutAction

    @Serializable
    @SerialName("signedOut")
    data object SignedOut : LogoutAction
}
