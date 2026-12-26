package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface RenameDeviceEvent {
    @Serializable
    @SerialName("save")
    data class Save(
        val name: String,
    ) : RenameDeviceEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : RenameDeviceEvent
}
