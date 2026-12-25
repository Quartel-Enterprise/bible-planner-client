package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.content.getBookIdOrNull
import com.quare.bibleplanner.feature.readingplan.presentation.content.toMotivationKey
import com.quare.bibleplanner.feature.readingplan.presentation.model.DayPlanPresentationModel
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel

internal class ReadingPlanStateMapper {
    fun map(state: ReadingPlanUiState): ReadingPlanState = ReadingPlanState(
        plan = state.selectedReadingPlan.name,
        loaded = (state as? ReadingPlanUiState.Loaded)?.let(::mapLoaded),
    )

    private fun mapLoaded(state: ReadingPlanUiState.Loaded): ReadingPlanLoadedState = ReadingPlanLoadedState(
        progress = state.progress,
        readDaysCount = state.readDaysCount,
        totalDaysCount = state.totalDaysCount,
        motivation = MotivationState(
            key = state.motivationMessage.toMotivationKey(),
            bookId = state.motivationMessage.getBookIdOrNull()?.name,
        ),
        status = mapStatus(state.planStatus),
        sections = mapSections(state),
    )

    // Why: the shared list decides the groups and the collapsed limit, so every UI shows the same weeks.
    private fun mapSections(state: ReadingPlanUiState.Loaded): List<WeekSectionState> {
        val items = buildReadingPlanWeekItems(state)
        val weeksByGroup = items
            .filterIsInstance<ReadingPlanListItem.Week>()
            .groupBy { item -> item.week.group }
        val totalsByGroup = items
            .filterIsInstance<ReadingPlanListItem.ShowMore>()
            .associate { item -> item.group to item.totalWeeks }
        return items.filterIsInstance<ReadingPlanListItem.SectionHeader>().map { header ->
            WeekSectionState(
                group = header.group.name,
                weeks = weeksByGroup[header.group].orEmpty().map { item -> mapWeek(item.week) },
                totalWeeks = totalsByGroup[header.group],
                isExpanded = when (header.group) {
                    WeekGroup.Current -> true
                    WeekGroup.Upcoming -> state.upcomingExpanded
                    WeekGroup.Completed -> state.completedExpanded
                },
            )
        }
    }

    private fun mapWeek(week: WeekPlanPresentationModel): WeekState = WeekState(
        number = week.weekPlan.number,
        readDaysCount = week.readDaysCount,
        totalDays = week.totalDays,
        isExpanded = week.isExpanded,
        days = week.dayPlans.map(::mapDay),
    )

    private fun mapDay(dayPlan: DayPlanPresentationModel): DayState = DayState(
        number = dayPlan.day.number,
        isRead = dayPlan.day.isRead,
        isToday = dayPlan.day.isToday,
        isOverdue = dayPlan.isOverdue,
        isActive = dayPlan.isActive,
        shouldShowYear = dayPlan.shouldShowYear,
        plannedReadDate = dayPlan.day.plannedReadDate?.toString(),
        passages = dayPlan.day.passages.map(::mapPassage),
    )

    private fun mapPassage(passage: PassageModel): PassageState = PassageState(
        bookId = passage.bookId.name,
        chapterRanges = passage.chapterRanges,
    )

    private fun mapStatus(status: PlanStatus): PlanStatusState = PlanStatusState(
        mode = status.mode.name,
        nextDay = status.nextDay?.let(::mapDayRef),
        todayDay = status.todayDay?.let(::mapDayRef),
        shownStreakDays = status.shownStreakDays,
        daysAhead = status.daysAhead,
        daysBehind = status.daysBehind,
    )

    private fun mapDayRef(day: PlanDayRef): PlanDayRefState = PlanDayRefState(
        weekNumber = day.weekNumber,
        dayNumber = day.dayNumber,
    )
}
