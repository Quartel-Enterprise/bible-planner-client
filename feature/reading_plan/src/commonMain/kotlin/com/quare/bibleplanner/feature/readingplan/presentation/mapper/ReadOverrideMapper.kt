package com.quare.bibleplanner.feature.readingplan.presentation.mapper

import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel

internal fun PlansModel.applyReadOverride(
    readingPlanType: ReadingPlanType,
    weekNumber: Int,
    dayNumber: Int,
    isRead: Boolean,
    nowMillis: Long,
): PlansModel {
    fun List<WeekPlanModel>.applyOverride(): List<WeekPlanModel> = applyReadOverride(
        weekNumber = weekNumber,
        dayNumber = dayNumber,
        isRead = isRead,
        nowMillis = nowMillis,
    )
    return when (readingPlanType) {
        ReadingPlanType.CHRONOLOGICAL -> copy(chronologicalOrder = chronologicalOrder.applyOverride())
        ReadingPlanType.BOOKS -> copy(booksOrder = booksOrder.applyOverride())
    }
}

private fun List<WeekPlanModel>.applyReadOverride(
    weekNumber: Int,
    dayNumber: Int,
    isRead: Boolean,
    nowMillis: Long,
): List<WeekPlanModel> = map { week ->
    if (week.number != weekNumber) {
        week
    } else {
        week.copy(
            days = week.days.map { day ->
                if (day.number != dayNumber) {
                    day
                } else {
                    day.copy(
                        isRead = isRead,
                        readTimestamp = if (isRead) day.readTimestamp ?: nowMillis else null,
                        passages = day.passages.map { it.copy(isRead = isRead) },
                    )
                }
            },
        )
    }
}
