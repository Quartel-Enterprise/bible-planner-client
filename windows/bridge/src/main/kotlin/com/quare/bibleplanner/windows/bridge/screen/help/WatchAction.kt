package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface WatchAction {
    @Serializable
    @SerialName("connected")
    data class Connected(
        val deviceName: String,
    ) : WatchAction
}
