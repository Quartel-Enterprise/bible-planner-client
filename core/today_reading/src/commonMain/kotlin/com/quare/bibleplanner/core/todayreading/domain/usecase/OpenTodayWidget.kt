package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState

// Why: with no day to read (the plan is done, or up to date) a tap on the widget only opens the app.
fun interface OpenTodayWidget {
    suspend operator fun invoke(
        state: TodayReadingState,
        day: PlanDayLocationModel?,
    )
}
