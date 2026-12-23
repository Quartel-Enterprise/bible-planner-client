package com.quare.bibleplanner.core.watch.presentation.daycomplete

import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.core.model.plan.PassageModel

sealed interface WatchDayCompleteUiState {
    data object Loading : WatchDayCompleteUiState

    data class Loaded(
        val timing: DayTimingState,
        val passages: List<PassageModel>,
        val streakDays: Int,
    ) : WatchDayCompleteUiState
}
