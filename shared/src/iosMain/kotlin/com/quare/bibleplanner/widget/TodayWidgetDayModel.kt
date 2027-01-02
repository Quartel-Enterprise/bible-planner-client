package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode

// Why: what the widget shows on one date, in values Swift writes to a file as they are. A finished plan names no reading.
data class TodayWidgetDayModel(
    val date: String,
    val mode: PlanMode,
    val stateName: String,
    val passagesLabel: String?,
    val dayIndex: Int,
    val totalDays: Int,
    val planProgress: Double,
    val dayToRead: PlanDayLocationModel?,
)
