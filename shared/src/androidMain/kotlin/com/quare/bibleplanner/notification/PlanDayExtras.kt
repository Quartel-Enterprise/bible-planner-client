package com.quare.bibleplanner.notification

import android.content.Intent
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType

private const val WEEK_NUMBER = "week_number"
private const val DAY_NUMBER = "day_number"
private const val PLAN_TYPE = "plan_type"
private const val NO_NUMBER = -1

// Why: the owner goes in the names, so what opens the app with a day is never taken for something else that does.
internal fun Intent.withPlanDay(
    owner: String,
    day: PlanDayLocationModel,
): Intent = apply {
    putExtra("${owner}_$WEEK_NUMBER", day.weekNumber)
    putExtra("${owner}_$DAY_NUMBER", day.dayNumber)
    putExtra("${owner}_$PLAN_TYPE", day.readingPlanType.name)
}

internal fun Intent.getPlanDayOrNull(owner: String): PlanDayLocationModel? = createPlanDayOrNull(
    weekNumber = getIntExtra("${owner}_$WEEK_NUMBER", NO_NUMBER).takeIf { number -> number != NO_NUMBER },
    dayNumber = getIntExtra("${owner}_$DAY_NUMBER", NO_NUMBER).takeIf { number -> number != NO_NUMBER },
    planTypeName = getStringExtra("${owner}_$PLAN_TYPE"),
)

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
