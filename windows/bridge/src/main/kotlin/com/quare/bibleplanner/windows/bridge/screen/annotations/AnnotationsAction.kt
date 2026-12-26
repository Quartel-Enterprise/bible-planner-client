package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AnnotationsAction {
    @Serializable
    @SerialName("removed")
    data object Removed : AnnotationsAction
}
