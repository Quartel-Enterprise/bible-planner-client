package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DayStudyCardEvent {
    @Serializable
    @SerialName("open")
    data object Open : DayStudyCardEvent
}
