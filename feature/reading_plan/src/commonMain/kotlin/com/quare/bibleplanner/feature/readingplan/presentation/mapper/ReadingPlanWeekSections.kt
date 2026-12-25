package com.quare.bibleplanner.feature.readingplan.presentation.mapper

import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanWeekSection
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup

// Why: React and the Windows app take the weeks by section, from the same list the other UIs draw row by row.
fun ReadingPlanUiState.Loaded.toWeekSections(): List<ReadingPlanWeekSection> {
    val items = buildReadingPlanWeekItems(this)
    val weeksByGroup = items
        .filterIsInstance<ReadingPlanListItem.Week>()
        .map(ReadingPlanListItem.Week::week)
        .groupBy { week -> week.group }
    val totalsByGroup = items
        .filterIsInstance<ReadingPlanListItem.ShowMore>()
        .associate { item -> item.group to item.totalWeeks }
    return items.filterIsInstance<ReadingPlanListItem.SectionHeader>().map { header ->
        ReadingPlanWeekSection(
            group = header.group,
            weeks = weeksByGroup[header.group].orEmpty(),
            totalWeeks = totalsByGroup[header.group],
            isExpanded = when (header.group) {
                WeekGroup.Current -> true
                WeekGroup.Upcoming -> upcomingExpanded
                WeekGroup.Completed -> completedExpanded
            },
        )
    }
}
