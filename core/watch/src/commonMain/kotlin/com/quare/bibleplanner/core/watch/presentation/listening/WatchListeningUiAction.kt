package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult

sealed interface WatchListeningUiAction {
    data object Close : WatchListeningUiAction

    // Why: with something still playing, the celebration leads back to the player.
    data class ShowDayComplete(
        val day: PlanDayLocationModel,
        val hasMoreToPlay: Boolean,
    ) : WatchListeningUiAction

    data class ShowOpenOnPhoneResult(
        val result: OpenOnPhoneResult,
    ) : WatchListeningUiAction
}
