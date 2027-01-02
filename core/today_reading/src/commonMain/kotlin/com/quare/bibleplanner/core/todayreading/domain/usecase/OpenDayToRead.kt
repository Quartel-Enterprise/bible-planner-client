package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: opens the reader on the day's first unread chapter.
fun interface OpenDayToRead {
    suspend operator fun invoke(day: PlanDayLocationModel)
}
