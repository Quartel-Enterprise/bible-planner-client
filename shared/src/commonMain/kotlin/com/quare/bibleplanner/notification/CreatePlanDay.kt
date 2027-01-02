package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType

// Why: null for what an older version of the app wrote and this one no longer knows.
fun createPlanDayOrNull(
    weekNumber: Int?,
    dayNumber: Int?,
    planTypeName: String?,
): PlanDayLocationModel? {
    val readingPlanType = ReadingPlanType.entries.find { type -> type.name == planTypeName }
    return if (weekNumber == null || dayNumber == null || readingPlanType == null) {
        null
    } else {
        PlanDayLocationModel(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        )
    }
}
