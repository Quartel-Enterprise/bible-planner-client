package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BackgroundStudiesEvent {
    @Serializable
    @SerialName("open")
    data class Open(
        val key: String,
    ) : BackgroundStudiesEvent

    @Serializable
    @SerialName("dismiss")
    data class Dismiss(
        val key: String,
    ) : BackgroundStudiesEvent
}
