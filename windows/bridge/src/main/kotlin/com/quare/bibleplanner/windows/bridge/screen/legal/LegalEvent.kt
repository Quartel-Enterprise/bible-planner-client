package com.quare.bibleplanner.windows.bridge.screen.legal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LegalEvent {
    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val link: LegalLinkState,
    ) : LegalEvent

    @Serializable
    @SerialName("retry")
    data object Retry : LegalEvent

    @Serializable
    @SerialName("back")
    data object Back : LegalEvent
}
