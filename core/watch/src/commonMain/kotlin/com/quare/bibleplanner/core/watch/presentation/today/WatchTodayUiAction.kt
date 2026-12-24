package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult

sealed interface WatchTodayUiAction {
    data class OpenDay(
        val day: PlanDayLocationModel,
    ) : WatchTodayUiAction

    data class OpenReader(
        val day: PlanDayLocationModel,
    ) : WatchTodayUiAction

    data class OpenListening(
        val day: PlanDayLocationModel,
    ) : WatchTodayUiAction

    data class ShowOpenOnPhoneResult(
        val result: OpenOnPhoneResult,
    ) : WatchTodayUiAction

    data class ShowDayComplete(
        val day: PlanDayLocationModel,
    ) : WatchTodayUiAction
}
