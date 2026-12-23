package com.quare.bibleplanner.notification

import android.content.Intent
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType

// Why: a notification closes by itself when tapped, but not when one of its buttons opens the app, which closes it.
const val READING_REMINDER_NOTIFICATION_ID: Int = 1003
private const val EXTRA_WEEK_NUMBER = "reading_reminder_week_number"
private const val EXTRA_DAY_NUMBER = "reading_reminder_day_number"
private const val EXTRA_PLAN_TYPE = "reading_reminder_plan_type"
private const val NO_NUMBER = -1

// Why: the day goes in the notification, so its buttons act on the day it shows even when pressed after midnight.
fun Intent.withReminderDay(location: PlanDayLocationModel): Intent = apply {
    putExtra(EXTRA_WEEK_NUMBER, location.weekNumber)
    putExtra(EXTRA_DAY_NUMBER, location.dayNumber)
    putExtra(EXTRA_PLAN_TYPE, location.readingPlanType.name)
}

fun Intent.getReminderDayOrNull(): PlanDayLocationModel? {
    val weekNumber = getIntExtra(EXTRA_WEEK_NUMBER, NO_NUMBER)
    val dayNumber = getIntExtra(EXTRA_DAY_NUMBER, NO_NUMBER)
    val planTypeName = getStringExtra(EXTRA_PLAN_TYPE)
    val readingPlanType = ReadingPlanType.entries.find { type -> type.name == planTypeName }
    return if (weekNumber == NO_NUMBER || dayNumber == NO_NUMBER || readingPlanType == null) {
        null
    } else {
        PlanDayLocationModel(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        )
    }
}
