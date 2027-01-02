package com.quare.bibleplanner.core.readingreminder.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

fun interface SnoozeReadingReminder {
    suspend operator fun invoke(location: PlanDayLocationModel)
}
