package com.quare.bibleplanner.wear.glance.tile

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

internal data class TodayTileContent(
    val title: String,
    val headline: String,
    val details: List<String>,
    val buttonText: String,
    val isMainAction: Boolean,
    val dayToMark: PlanDayLocationModel?,
)
