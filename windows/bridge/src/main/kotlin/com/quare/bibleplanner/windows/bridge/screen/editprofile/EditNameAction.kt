package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EditNameAction {
    @Serializable
    @SerialName("saved")
    data object Saved : EditNameAction
}
