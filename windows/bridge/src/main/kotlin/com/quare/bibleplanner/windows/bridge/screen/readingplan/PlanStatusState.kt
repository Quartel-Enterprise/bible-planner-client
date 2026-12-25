package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

@Serializable
internal data class PlanStatusState(
    val mode: String,
    val nextDay: PlanDayRefState?,
    val todayDay: PlanDayRefState?,
    val totalDays: Int,
    val shownStreakDays: Int,
    val daysAhead: Int,
    val daysBehind: Int,
    val daysSinceLastRead: Int?,
)
