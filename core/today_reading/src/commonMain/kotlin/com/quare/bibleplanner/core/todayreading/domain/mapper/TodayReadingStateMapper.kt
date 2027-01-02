package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState

fun TodayReadingModel.toState(): TodayReadingState = when (this) {
    is TodayReadingModel.Due -> if (mode == PlanMode.Behind) TodayReadingState.LATE else TodayReadingState.DUE
    is TodayReadingModel.UpToDate -> TodayReadingState.UP_TO_DATE
    is TodayReadingModel.PlanDone -> TodayReadingState.PLAN_DONE
}
