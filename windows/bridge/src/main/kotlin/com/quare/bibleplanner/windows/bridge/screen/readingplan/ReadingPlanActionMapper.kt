package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiAction

internal class ReadingPlanActionMapper {
    // Why: null for what no event this app sends leads to.
    fun mapOrNull(action: ReadingPlanUiAction): ReadingPlanAction? = when (action) {
        ReadingPlanUiAction.ShowNoProgressToDelete -> ReadingPlanAction.NoProgressToDelete
        is ReadingPlanUiAction.OpenLink -> null
    }
}
