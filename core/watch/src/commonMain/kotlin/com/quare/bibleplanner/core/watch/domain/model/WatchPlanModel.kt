package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel

data class WatchPlanModel(
    val readingPlanType: ReadingPlanType,
    val weeks: List<WeekPlanModel>,
    val status: PlanStatus,
)
