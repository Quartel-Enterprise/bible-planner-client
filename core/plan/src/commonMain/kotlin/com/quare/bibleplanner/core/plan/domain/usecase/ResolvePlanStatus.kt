package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.WeekPlanModel

fun interface ResolvePlanStatus {
    operator fun invoke(weeks: List<WeekPlanModel>): PlanStatus
}
