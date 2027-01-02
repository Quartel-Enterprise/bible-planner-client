package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/*
 * Why: Apple's systems draw widgets in a process without the database, so the app leaves them what to draw. Today's
 * reading changes at midnight with the app closed, so this answers the next days too, as if nothing else were read
 * until then.
 */
class TodayReadingDaysMapper(
    private val resolvePlanStatus: ResolvePlanStatus,
    private val getToday: GetToday,
) {
    fun map(plan: SelectedPlanModel): List<TodayReadingDayModel> {
        val today = getToday()
        return List(DAY_COUNT) { index -> plan.toDay(today.plus(DatePeriod(days = index))) }
    }

    fun mapToday(plan: SelectedPlanModel): TodayReadingDayModel = plan.toDay(getToday())

    private fun SelectedPlanModel.toDay(date: LocalDate): TodayReadingDayModel {
        val weeksOnDate = weeks.withToday(date)
        val statusOnDate = resolvePlanStatus(weeksOnDate)
        return TodayReadingDayModel(
            date = date,
            reading = copy(
                weeks = weeksOnDate,
                status = statusOnDate,
            ).toTodayReading(),
            planProgress = statusOnDate.toProgress(),
        )
    }

    // Why: it runs for each of the days ahead on every change of the plan, so only the weeks whose today moved are copied.
    private fun List<WeekPlanModel>.withToday(date: LocalDate): List<WeekPlanModel> = map { week ->
        if (week.days.all { day -> day.isToday == day.isPlannedFor(date) }) {
            week
        } else {
            week.copy(days = week.days.map { day -> day.copy(isToday = day.isPlannedFor(date)) })
        }
    }

    private fun DayModel.isPlannedFor(date: LocalDate): Boolean = plannedReadDate == date

    private fun PlanStatus.toProgress(): Double = if (totalDays == 0) 0.0 else readDays.toDouble() / totalDays

    private companion object {
        const val DAY_COUNT = 7
    }
}
