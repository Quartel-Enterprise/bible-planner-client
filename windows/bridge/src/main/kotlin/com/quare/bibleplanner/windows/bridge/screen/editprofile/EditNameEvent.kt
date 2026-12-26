package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EditNameEvent {
    @Serializable
    @SerialName("save")
    data class Save(
        val name: String,
    ) : EditNameEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : EditNameEvent
}
