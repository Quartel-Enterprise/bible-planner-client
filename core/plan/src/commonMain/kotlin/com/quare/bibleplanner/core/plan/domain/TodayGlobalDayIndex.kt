package com.quare.bibleplanner.core.plan.domain

import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/*
 * Why: after the plan's last day no day is today, but the unread ones are still late, later each day, so the count goes
 * on past the end. A plan without dates, or one yet to start, has no today.
 */
fun List<WeekPlanModel>.getTodayGlobalDayIndex(today: LocalDate): Int? = firstNotNullOfOrNull { week ->
    week.days
        .find { day -> day.isToday }
        ?.let { day ->
            getGlobalDayIndex(
                weekNumber = week.number,
                dayNumber = day.number,
            )
        }
} ?: getIndexAfterLastDay(today)

private fun List<WeekPlanModel>.getIndexAfterLastDay(today: LocalDate): Int? {
    val lastWeek = lastOrNull() ?: return null
    val lastDay = lastWeek.days.lastOrNull() ?: return null
    val daysAfterLast = lastDay.plannedReadDate?.daysUntil(today) ?: return null
    if (daysAfterLast <= 0) return null
    return daysAfterLast + getGlobalDayIndex(
        weekNumber = lastWeek.number,
        dayNumber = lastDay.number,
    )
}
