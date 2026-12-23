package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

sealed interface WatchListeningUiAction {
    data object Close : WatchListeningUiAction

    data class ShowDayComplete(
        val day: PlanDayLocationModel,
    ) : WatchListeningUiAction

    data class ShowOpenOnPhoneResult(
        val isOpened: Boolean,
    ) : WatchListeningUiAction
}
