package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

@Serializable
internal data class WeekState(
    val number: Int,
    val readDaysCount: Int,
    val totalDays: Int,
    val isExpanded: Boolean,
    val days: List<DayState>,
)
