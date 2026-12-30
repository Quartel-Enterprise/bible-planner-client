package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

sealed interface WatchReaderUiAction {
    data object Close : WatchReaderUiAction

    data class OpenReader(
        val day: PlanDayLocationModel,
        val rowIndex: Int,
    ) : WatchReaderUiAction

    data class OpenListening(
        val day: PlanDayLocationModel,
        val rowIndex: Int,
    ) : WatchReaderUiAction

    data class ShowDayComplete(
        val day: PlanDayLocationModel,
    ) : WatchReaderUiAction

    data object OpenVersions : WatchReaderUiAction
}
