package com.quare.bibleplanner.core.watch.presentation.glance

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.presentation.today.toTodayUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/*
 * Why: watchOS draws its widgets in a process without the database, so the app leaves them what to draw. Today's reading
 * changes at midnight with the app closed, so it leaves the next days too, as if nothing else were read until then.
 */
class WatchGlanceTimelinePresenter internal constructor(
    private val glancePresenter: WatchGlancePresenter,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val localDateTimeProvider: LocalDateTimeProvider,
) {
    // Why: a new start date, or a later day read, changes the days ahead and not what today shows.
    fun observeChanges(): Flow<Unit> = glancePresenter
        .observePlanOrNull()
        .map { plan -> plan.toDays() }
        .distinctUntilChanged()
        .map { }

    suspend fun loadDays(): List<WatchGlanceDay> = glancePresenter.loadPlanOrNull().toDays()

    suspend fun loadDaysAfterMarking(day: PlanDayLocationModel): List<WatchGlanceDay> =
        glancePresenter.loadPlanAfterMarkingOrNull(day).toDays()

    private fun WatchPlanModel?.toDays(): List<WatchGlanceDay> = this?.toGlanceDays() ?: listOf(
        WatchGlanceDay(
            date = getToday(),
            uiState = WatchGlanceUiState.NotConnected,
            planProgress = 0.0,
        ),
    )

    private fun getToday(): LocalDate =
        localDateTimeProvider.getLocalDateTime(currentTimestampProvider.getCurrentTimestamp()).date

    private fun WatchPlanModel.toGlanceDays(): List<WatchGlanceDay> {
        val today = getToday()
        return List(DAY_COUNT) { index -> toGlanceDay(today.plus(DatePeriod(days = index))) }
    }

    private fun WatchPlanModel.toGlanceDay(date: LocalDate): WatchGlanceDay {
        val weeksOnDate = weeks.withToday(date)
        val statusOnDate = resolvePlanStatus(weeksOnDate)
        val planOnDate = copy(
            weeks = weeksOnDate,
            status = statusOnDate,
        )
        return WatchGlanceDay(
            date = date,
            uiState = WatchGlanceUiState.Connected(planOnDate.toTodayUiState(queuedMarks = null)),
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
