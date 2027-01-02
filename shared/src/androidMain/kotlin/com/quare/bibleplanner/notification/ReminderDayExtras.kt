package com.quare.bibleplanner.notification

import android.content.Intent
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: a notification closes by itself when tapped, but not when one of its buttons opens the app, which closes it.
const val READING_REMINDER_NOTIFICATION_ID: Int = 1003
private const val EXTRAS_OWNER = "reading_reminder"

// Why: the day goes in the notification, so its buttons act on the day it shows even when pressed after midnight.
fun Intent.withReminderDay(location: PlanDayLocationModel): Intent = withPlanDay(
    owner = EXTRAS_OWNER,
    day = location,
)

fun Intent.getReminderDayOrNull(): PlanDayLocationModel? = getPlanDayOrNull(EXTRAS_OWNER)
