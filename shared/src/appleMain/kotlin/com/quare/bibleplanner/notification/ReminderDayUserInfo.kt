package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import platform.Foundation.NSNumber

private const val KEY_WEEK_NUMBER = "week_number"
private const val KEY_DAY_NUMBER = "day_number"
private const val KEY_PLAN_TYPE = "plan_type"

// Why: the day goes in the notification, so its buttons act on the day it shows even when pressed after midnight.
internal fun PlanDayLocationModel.toUserInfo(): Map<Any?, Any> = mapOf(
    KEY_WEEK_NUMBER to weekNumber,
    KEY_DAY_NUMBER to dayNumber,
    KEY_PLAN_TYPE to readingPlanType.name,
)

internal fun Map<Any?, *>.toReminderDayOrNull(): PlanDayLocationModel? = createPlanDayOrNull(
    weekNumber = getIntOrNull(KEY_WEEK_NUMBER),
    dayNumber = getIntOrNull(KEY_DAY_NUMBER),
    planTypeName = this[KEY_PLAN_TYPE] as? String,
)

// Why: a number read back from the system comes as an NSNumber or already as a Kotlin one.
private fun Map<Any?, *>.getIntOrNull(key: String): Int? = when (val value = this[key]) {
    is Number -> value.toInt()
    is NSNumber -> value.intValue
    else -> null
}
