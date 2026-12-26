package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PhotoAction {
    @Serializable
    @SerialName("notify")
    data class Notify(
        val message: EditProfileMessage,
    ) : PhotoAction
}
