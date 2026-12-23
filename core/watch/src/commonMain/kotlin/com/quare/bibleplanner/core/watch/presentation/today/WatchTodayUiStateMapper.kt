package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel

internal fun WatchPlanModel.toTodayUiState(queuedMarks: Int?): WatchTodayUiState {
    val nextDay = status.nextDay ?: return WatchTodayUiState.PlanDone(
        totalDays = status.totalDays,
        queuedMarks = queuedMarks,
    )
    val location = nextDay.toLocation(readingPlanType)
    return if (status.mode == PlanMode.CaughtUp || status.mode == PlanMode.Ahead) {
        WatchTodayUiState.UpToDate(
            mode = status.mode,
            nextDay = location,
            nextDayIndex = nextDay.globalIndex,
            nextPassages = nextDay.passages,
            streakDays = status.shownStreakDays,
            queuedMarks = queuedMarks,
        )
    } else {
        WatchTodayUiState.Reading(
            mode = status.mode,
            day = location,
            dayIndex = nextDay.globalIndex,
            totalDays = status.totalDays,
            passages = nextDay.passages,
            streakDays = status.shownStreakDays,
            queuedMarks = queuedMarks,
        )
    }
}

private fun PlanDayRef.toLocation(readingPlanType: ReadingPlanType): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)
