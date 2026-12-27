package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ShareImageAction {
    @Serializable
    @SerialName("pickPhoto")
    data object PickPhoto : ShareImageAction

    @Serializable
    @SerialName("photoFailed")
    data object PhotoFailed : ShareImageAction
}
