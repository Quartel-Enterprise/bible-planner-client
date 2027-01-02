package com.quare.bibleplanner.core.watch.presentation.glance

import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.watch.presentation.today.toTodayUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Why: watchOS draws its widgets in a process without the database, so the app leaves them what to draw for some days.
class WatchGlanceTimelinePresenter internal constructor(
    private val glancePresenter: WatchGlancePresenter,
    private val todayReadingDaysMapper: TodayReadingDaysMapper,
    private val getToday: GetToday,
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

    private fun SelectedPlanModel?.toDays(): List<WatchGlanceDay> =
        this?.let { plan -> todayReadingDaysMapper.map(plan).map { day -> day.toGlanceDay() } }
            ?: listOf(
                WatchGlanceDay(
                    date = getToday(),
                    uiState = WatchGlanceUiState.NotConnected,
                    planProgress = 0.0,
                ),
            )

    private fun TodayReadingDayModel.toGlanceDay(): WatchGlanceDay = WatchGlanceDay(
        date = date,
        uiState = WatchGlanceUiState.Connected(reading.toTodayUiState(queuedMarks = null)),
        planProgress = planProgress,
    )
}
