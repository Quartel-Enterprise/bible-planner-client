package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface RemindersEvent {
    // Why: whether Windows shows this app's notifications, which only the app can ask it.
    @Serializable
    @SerialName("setAllowed")
    data class SetAllowed(
        val isAllowed: Boolean,
    ) : RemindersEvent

    // Why: a notification was clicked.
    @Serializable
    @SerialName("openDay")
    data class OpenDay(
        val plan: ReadingPlanType,
        val weekNumber: Int,
        val dayNumber: Int,
    ) : RemindersEvent
}
