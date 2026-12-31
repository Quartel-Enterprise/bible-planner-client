package com.quare.bibleplanner.windows.bridge.screen.bookfinale

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BookFinaleEvent {
    @Serializable
    @SerialName("endFinale")
    data object EndFinale : BookFinaleEvent

    @Serializable
    @SerialName("failCover")
    data object FailCover : BookFinaleEvent

    @Serializable
    @SerialName("replayFinale")
    data object ReplayFinale : BookFinaleEvent

    @Serializable
    @SerialName("continue")
    data object Continue : BookFinaleEvent

    @Serializable
    @SerialName("close")
    data object Close : BookFinaleEvent
}
