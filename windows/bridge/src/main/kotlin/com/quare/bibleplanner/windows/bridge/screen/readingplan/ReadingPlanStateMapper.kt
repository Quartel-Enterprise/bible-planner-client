package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.getBookIdOrNull
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.toMotivationKey
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.toWeekSections
import com.quare.bibleplanner.feature.readingplan.presentation.model.DayPlanPresentationModel
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanWeekSection
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel

internal class ReadingPlanStateMapper {
    fun map(state: ReadingPlanUiState): ReadingPlanState = ReadingPlanState(
        plan = state.selectedReadingPlan.name,
        loaded = (state as? ReadingPlanUiState.Loaded)?.let(::mapLoaded),
        scrollToWeekNumber = state.scrollToWeekNumber,
        scrollToWeekIsAutomatic = state.scrollToWeekIsAutomatic,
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
        sections = state.toWeekSections().map(::mapSection),
        flashTargetGlobalIndex = state.flashTargetGlobalIndex,
    )

    private fun mapSection(section: ReadingPlanWeekSection): WeekSectionState = WeekSectionState(
        group = section.group.name,
        weeks = section.weeks.map(::mapWeek),
        totalWeeks = section.totalWeeks,
        isExpanded = section.isExpanded,
    )

    private fun mapWeek(week: WeekPlanPresentationModel): WeekState = WeekState(
        number = week.weekPlan.number,
        readDaysCount = week.readDaysCount,
        totalDays = week.totalDays,
        isExpanded = week.isExpanded,
        days = week.dayPlans.map(::mapDay),
    )

    private fun mapDay(dayPlan: DayPlanPresentationModel): DayState = DayState(
        number = dayPlan.day.number,
        globalIndex = dayPlan.globalDayIndex,
        isRead = dayPlan.day.isRead,
        isToday = dayPlan.day.isToday,
        isOverdue = dayPlan.isOverdue,
        isActive = dayPlan.isActive,
        isAccented = dayPlan.isAccented,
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
        totalDays = status.totalDays,
        shownStreakDays = status.shownStreakDays,
        daysAhead = status.daysAhead,
        daysBehind = status.daysBehind,
        daysSinceLastRead = status.daysSinceLastRead,
    )

    private fun mapDayRef(day: PlanDayRef): PlanDayRefState = PlanDayRefState(
        weekNumber = day.weekNumber,
        dayNumber = day.dayNumber,
        globalIndex = day.globalIndex,
        passages = day.passages.map(::mapPassage),
        plannedReadDate = day.plannedReadDate?.toString(),
    )
}
