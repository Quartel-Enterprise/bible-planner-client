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
    data class Day(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
    ) : WearRoute

    @Serializable
    data class DayComplete(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
    ) : WearRoute
}

internal fun PlanDayLocationModel.toDayRoute(): WearRoute.Day = WearRoute.Day(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun PlanDayLocationModel.toDayCompleteRoute(): WearRoute.DayComplete = WearRoute.DayComplete(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun WearRoute.Day.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun WearRoute.DayComplete.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)
