package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DayStudyCardEvent {
    @Serializable
    @SerialName("open")
    data object Open : DayStudyCardEvent

    // Why: the page was in view with the study ready, and only the app knows which page is.
    @Serializable
    @SerialName("seen")
    data object Seen : DayStudyCardEvent
}
