package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

@Serializable
internal data class PlanDayRefState(
    val weekNumber: Int,
    val dayNumber: Int,
)
