package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ProfileAction {
    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val url: String,
    ) : ProfileAction

    @Serializable
    @SerialName("notify")
    data class Notify(
        val notice: ProfileNotice,
    ) : ProfileAction
}
