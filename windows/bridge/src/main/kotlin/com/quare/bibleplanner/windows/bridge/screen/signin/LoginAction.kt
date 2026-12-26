package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LoginAction {
    @Serializable
    @SerialName("openPage")
    data class OpenPage(
        val url: String,
    ) : LoginAction
}
