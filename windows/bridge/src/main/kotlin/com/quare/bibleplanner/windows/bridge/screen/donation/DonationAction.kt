package com.quare.bibleplanner.windows.bridge.screen.donation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DonationAction {
    @Serializable
    @SerialName("copy")
    data class Copy(
        val text: String,
    ) : DonationAction

    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val url: String,
    ) : DonationAction
}
