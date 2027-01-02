package com.quare.bibleplanner.core.plan.domain

import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/*
 * Why: after the plan's last day no day is today, but the unread ones are still late, later each day, so the count goes
 * on past the end. A plan without dates, or one yet to start, has no today. It goes by the dates, not by the days marked
 * as today, whose marks may be of an earlier date in an app that spent the night in the background.
 */
fun List<WeekPlanModel>.findTodayGlobalDayIndexOrNull(today: LocalDate): Int? {
    val firstWeek = firstOrNull() ?: return null
    val firstDay = firstWeek.days.firstOrNull() ?: return null
    val daysSinceStart = firstDay.plannedReadDate?.daysUntil(today) ?: return null
    if (daysSinceStart < 0) return null
    return daysSinceStart + getGlobalDayIndex(
        weekNumber = firstWeek.number,
        dayNumber = firstDay.number,
    )
}
