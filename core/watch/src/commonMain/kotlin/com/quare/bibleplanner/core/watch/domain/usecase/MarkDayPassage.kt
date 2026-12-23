package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel

// Why: true when this mark is the one that completed the day, which is when the watch celebrates it.
fun interface MarkDayPassage {
    suspend operator fun invoke(
        day: PlanDayLocationModel,
        row: WatchDayPassageModel,
        isRead: Boolean,
        source: String,
    ): Boolean
}
