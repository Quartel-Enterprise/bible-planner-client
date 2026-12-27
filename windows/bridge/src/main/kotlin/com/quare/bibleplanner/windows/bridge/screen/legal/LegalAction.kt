package com.quare.bibleplanner.windows.bridge.screen.legal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LegalAction {
    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val url: String,
    ) : LegalAction

    // Why: block is null for the top of the text.
    @Serializable
    @SerialName("scrollTo")
    data class ScrollTo(
        val block: Int?,
    ) : LegalAction
}
