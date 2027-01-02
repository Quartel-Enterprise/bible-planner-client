package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel

internal fun TodayReadingModel.toTodayUiState(queuedMarks: Int?): WatchTodayUiState = when (this) {
    is TodayReadingModel.Due -> WatchTodayUiState.Reading(
        mode = mode,
        day = day,
        dayIndex = dayIndex,
        totalDays = totalDays,
        passages = passages,
        streakDays = streakDays,
        queuedMarks = queuedMarks,
    )

    is TodayReadingModel.UpToDate -> WatchTodayUiState.UpToDate(
        mode = mode,
        nextDay = nextDay,
        nextDayIndex = nextDayIndex,
        nextPassages = nextPassages,
        streakDays = streakDays,
        queuedMarks = queuedMarks,
    )

    is TodayReadingModel.PlanDone -> WatchTodayUiState.PlanDone(
        totalDays = totalDays,
        queuedMarks = queuedMarks,
    )
}
