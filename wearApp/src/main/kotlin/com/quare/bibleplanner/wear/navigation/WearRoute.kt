package com.quare.bibleplanner.wear.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface WearRoute : NavKey {
    @Serializable
    data object Today : WearRoute

    @Serializable
    data class DayComplete(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
    ) : WearRoute {
        constructor(day: PlanDayLocationModel) : this(
            weekNumber = day.weekNumber,
            dayNumber = day.dayNumber,
            readingPlanType = day.readingPlanType,
        )

        fun toDay(): PlanDayLocationModel = PlanDayLocationModel(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        )
    }
}
