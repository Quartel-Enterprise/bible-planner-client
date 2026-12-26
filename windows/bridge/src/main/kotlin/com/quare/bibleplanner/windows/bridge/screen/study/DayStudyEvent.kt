package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DayStudyEvent {
    // Why: opens the study that exists, or generates it.
    @Serializable
    @SerialName("open")
    data object Open : DayStudyEvent

    @Serializable
    @SerialName("retry")
    data object Retry : DayStudyEvent

    @Serializable
    @SerialName("askAi")
    data object AskAi : DayStudyEvent

    @Serializable
    @SerialName("back")
    data object Back : DayStudyEvent
}
