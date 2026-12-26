package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PhotoSourceEvent {
    @Serializable
    @SerialName("useProvider")
    data object UseProvider : PhotoSourceEvent

    @Serializable
    @SerialName("remove")
    data object Remove : PhotoSourceEvent

    @Serializable
    @SerialName("openPicker")
    data object OpenPicker : PhotoSourceEvent

    @Serializable
    @SerialName("pick")
    data class Pick(
        val path: String,
    ) : PhotoSourceEvent

    @Serializable
    @SerialName("close")
    data object Close : PhotoSourceEvent
}
