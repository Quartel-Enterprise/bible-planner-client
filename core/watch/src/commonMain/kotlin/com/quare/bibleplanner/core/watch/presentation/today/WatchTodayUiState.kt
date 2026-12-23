package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode

sealed interface WatchTodayUiState {
    data object Loading : WatchTodayUiState

    data class Reading(
        val mode: PlanMode,
        val day: PlanDayLocationModel,
        val dayIndex: Int,
        val totalDays: Int,
        val passages: List<PassageModel>,
        val streakDays: Int,
        val queuedMarks: Int?,
    ) : WatchTodayUiState

    data class UpToDate(
        val mode: PlanMode,
        val nextDay: PlanDayLocationModel,
        val nextDayIndex: Int,
        val nextPassages: List<PassageModel>,
        val streakDays: Int,
        val queuedMarks: Int?,
    ) : WatchTodayUiState

    data class PlanDone(
        val totalDays: Int,
        val queuedMarks: Int?,
    ) : WatchTodayUiState
}
