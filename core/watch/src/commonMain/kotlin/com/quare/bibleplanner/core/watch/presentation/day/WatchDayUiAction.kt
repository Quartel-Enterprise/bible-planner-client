package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

sealed interface WatchDayUiAction {
    data class OpenReader(
        val day: PlanDayLocationModel,
        val rowIndex: Int,
    ) : WatchDayUiAction

    data class ShowDayComplete(
        val day: PlanDayLocationModel,
    ) : WatchDayUiAction

    data object Close : WatchDayUiAction

    data object OpenVersions : WatchDayUiAction
}
