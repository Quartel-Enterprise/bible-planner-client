package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.getBookIdOrNull
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.toMotivationKey
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.toWeekSections
import com.quare.bibleplanner.feature.readingplan.presentation.model.DayPlanPresentationModel
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanWeekSection
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel

/*
 * Why: the mapping of ReadingPlanPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun ReadingPlanUiState.toJs(): JsReadingPlanState = JsReadingPlanState(
    plan = selectedReadingPlan.toJsKey(),
    loaded = (this as? ReadingPlanUiState.Loaded)?.toJsLoaded(),
    scrollToWeekNumber = scrollToWeekNumber,
    scrollToWeekIsAutomatic = scrollToWeekIsAutomatic,
)

private fun ReadingPlanUiState.Loaded.toJsLoaded(): JsReadingPlanLoaded = JsReadingPlanLoaded(
    progress = progress.toDouble(),
    readDaysCount = readDaysCount,
    totalDaysCount = totalDaysCount,
    motivation = motivationMessage.toJs(),
    status = planStatus.toJs(),
    sections = toWeekSections().map { it.toJs() }.toTypedArray(),
    flashTargetGlobalIndex = flashTargetGlobalIndex,
)

private fun ReadingPlanWeekSection.toJs(): JsWeekSection = JsWeekSection(
    group = group.toJsKey(),
    weeks = weeks.map { it.toJs() }.toTypedArray(),
    totalWeeks = totalWeeks,
    isExpanded = isExpanded,
)

private fun WeekPlanPresentationModel.toJs(): JsWeek = JsWeek(
    number = weekPlan.number,
    readDaysCount = readDaysCount,
    totalDays = totalDays,
    isExpanded = isExpanded,
    days = dayPlans.map { it.toJs() }.toTypedArray(),
)

private fun DayPlanPresentationModel.toJs(): JsPlanDay = JsPlanDay(
    number = day.number,
    globalIndex = globalDayIndex,
    isRead = day.isRead,
    isToday = day.isToday,
    isOverdue = isOverdue,
    isActive = isActive,
    isAccented = isAccented,
    shouldShowYear = shouldShowYear,
    plannedReadDate = day.plannedReadDate?.toString(),
    passages = day.passages.toJsPassages(),
)

private fun PlanStatus.toJs(): JsPlanStatus = JsPlanStatus(
    mode = when (mode) {
        PlanMode.New -> "new"
        PlanMode.OnTrack -> "on_track"
        PlanMode.CaughtUp -> "caught_up"
        PlanMode.Ahead -> "ahead"
        PlanMode.Behind -> "behind"
        PlanMode.Done -> "done"
    },
    nextDay = nextDay?.toJs(),
    todayDay = todayDay?.toJs(),
    totalDays = totalDays,
    shownStreakDays = shownStreakDays,
    daysAhead = daysAhead,
    daysBehind = daysBehind,
    daysSinceLastRead = daysSinceLastRead,
)

private fun PlanDayRef.toJs(): JsPlanDayRef = JsPlanDayRef(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    globalIndex = globalIndex,
    passages = passages.toJsPassages(),
    plannedReadDate = plannedReadDate?.toString(),
)

internal fun List<PassageModel>.toJsPassages(): Array<JsPassage> = map { passage ->
    JsPassage(
        bookId = passage.bookId.name,
        chapterRanges = passage.chapterRanges,
    )
}.toTypedArray()

private fun PlanMotivationMessage.toJs(): JsPlanMotivation = JsPlanMotivation(
    key = toMotivationKey(),
    bookId = getBookIdOrNull()?.name,
)

internal fun ReadingPlanType.toJsKey(): String = when (this) {
    ReadingPlanType.CHRONOLOGICAL -> "chronological"
    ReadingPlanType.BOOKS -> "books"
}

private fun WeekGroup.toJsKey(): String = when (this) {
    WeekGroup.Current -> "current"
    WeekGroup.Upcoming -> "upcoming"
    WeekGroup.Completed -> "completed"
}
