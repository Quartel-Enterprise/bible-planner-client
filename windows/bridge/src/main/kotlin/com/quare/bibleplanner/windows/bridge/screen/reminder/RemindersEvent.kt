package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface RemindersEvent {
    // Why: what was pressed in a notification, which is about one day of a plan.
    sealed interface OfDay : RemindersEvent {
        val plan: ReadingPlanType
        val weekNumber: Int
        val dayNumber: Int

        val location: PlanDayLocationModel
            get() = PlanDayLocationModel(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
                readingPlanType = plan,
            )
    }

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
        override val plan: ReadingPlanType,
        override val weekNumber: Int,
        override val dayNumber: Int,
    ) : OfDay

    @Serializable
    @SerialName("markRead")
    data class MarkRead(
        override val plan: ReadingPlanType,
        override val weekNumber: Int,
        override val dayNumber: Int,
    ) : OfDay

    @Serializable
    @SerialName("snooze")
    data class Snooze(
        override val plan: ReadingPlanType,
        override val weekNumber: Int,
        override val dayNumber: Int,
    ) : OfDay
}
