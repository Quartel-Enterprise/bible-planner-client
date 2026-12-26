package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReadingPlanAction {
    @Serializable
    @SerialName("noProgressToDelete")
    data object NoProgressToDelete : ReadingPlanAction
}
