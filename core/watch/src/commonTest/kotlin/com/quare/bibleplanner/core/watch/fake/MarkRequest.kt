package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel

internal data class MarkRequest(
    val day: PlanDayLocationModel,
    val row: WatchDayPassageModel,
    val isRead: Boolean,
    val source: String,
)
