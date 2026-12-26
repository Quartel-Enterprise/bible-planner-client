package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ErrorAction {
    @Serializable
    @SerialName("error")
    data object Failed : ErrorAction
}
