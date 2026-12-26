package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EditProfileEvent {
    @Serializable
    @SerialName("changeName")
    data object ChangeName : EditProfileEvent

    @Serializable
    @SerialName("changePhoto")
    data object ChangePhoto : EditProfileEvent

    @Serializable
    @SerialName("close")
    data object Close : EditProfileEvent
}
