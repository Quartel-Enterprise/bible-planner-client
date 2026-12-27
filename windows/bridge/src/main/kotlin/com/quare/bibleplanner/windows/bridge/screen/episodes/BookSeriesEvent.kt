package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BookSeriesEvent {
    @Serializable
    @SerialName("open")
    data object Open : BookSeriesEvent

    @Serializable
    @SerialName("continue")
    data object Continue : BookSeriesEvent
}
