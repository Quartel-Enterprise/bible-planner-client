package com.quare.bibleplanner.core.readingreminder.domain.mapper

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel

internal fun DayModel.toReadingReminder(
    weekNumber: Int,
    readingPlanType: ReadingPlanType,
    totalDays: Int,
): ReadingReminderModel = ReadingReminderModel(
    location = PlanDayLocationModel(
        weekNumber = weekNumber,
        dayNumber = number,
        readingPlanType = readingPlanType,
    ),
    passages = passages,
    dayIndex = getGlobalDayIndex(
        weekNumber = weekNumber,
        dayNumber = number,
    ),
    totalDays = totalDays,
)
