package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LoginEvent {
    @Serializable
    @SerialName("signIn")
    data class SignIn(
        val provider: LoginProvider,
    ) : LoginEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : LoginEvent
}
