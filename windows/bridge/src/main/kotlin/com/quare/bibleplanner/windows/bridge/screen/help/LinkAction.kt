package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LinkAction {
    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val url: String,
    ) : LinkAction
}
