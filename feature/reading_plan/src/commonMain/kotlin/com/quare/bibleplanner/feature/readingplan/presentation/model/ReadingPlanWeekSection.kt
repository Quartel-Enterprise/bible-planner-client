package com.quare.bibleplanner.feature.readingplan.presentation.model

// Why: totalWeeks is set only when the group has more weeks than it shows collapsed, so it gets a show more button.
data class ReadingPlanWeekSection(
    val group: WeekGroup,
    val weeks: List<WeekPlanPresentationModel>,
    val totalWeeks: Int?,
    val isExpanded: Boolean,
)
