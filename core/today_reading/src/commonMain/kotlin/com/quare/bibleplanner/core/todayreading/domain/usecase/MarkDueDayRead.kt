package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: true only when this call is what marked the day, so the caller knows whether there is something to sync.
fun interface MarkDueDayRead {
    suspend operator fun invoke(
        day: PlanDayLocationModel,
        source: String,
    ): Boolean
}
