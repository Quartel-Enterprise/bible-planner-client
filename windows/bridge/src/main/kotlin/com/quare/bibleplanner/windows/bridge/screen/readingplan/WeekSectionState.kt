package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

// Why: totalWeeks is set only when the group has more weeks than it shows collapsed, so it gets a show more button.
@Serializable
internal data class WeekSectionState(
    val group: String,
    val weeks: List<WeekState>,
    val totalWeeks: Int?,
    val isExpanded: Boolean,
)
