package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel

internal fun wholeBookPassage(bookId: BookId): PassageModel = PassageModel(
    bookId = bookId,
    chapters = emptyList(),
    isRead = false,
    chapterRanges = null,
)

// A chapter the plan splits: these verses of Genesis 1, with the others on another day or row.
internal fun genesisVerses(
    startVerse: Int?,
    endVerse: Int?,
): PassageModel = PassageModel(
    bookId = BookId.GEN,
    chapters = listOf(
        ChapterModel(
            number = 1,
            startVerse = startVerse,
            endVerse = endVerse,
            bookId = BookId.GEN,
        ),
    ),
    isRead = false,
    chapterRanges = null,
)

internal fun dayLocation(
    weekNumber: Int,
    dayNumber: Int,
): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
)

// With no nextDay the plan is finished.
internal fun watchPlan(
    weeks: List<WeekPlanModel>,
    nextDay: PlanDayLocationModel?,
): SelectedPlanModel = SelectedPlanModel(
    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    weeks = weeks,
    status = planStatus(
        mode = if (nextDay == null) PlanMode.Done else PlanMode.OnTrack,
        nextDay = nextDay?.let { day ->
            PlanDayRef(
                weekNumber = day.weekNumber,
                dayNumber = day.dayNumber,
                globalIndex = day.dayNumber,
                passages = weeks
                    .first { week -> week.number == day.weekNumber }
                    .days
                    .first { planDay -> planDay.number == day.dayNumber }
                    .passages,
                plannedReadDate = null,
            )
        },
        totalDays = weeks.sumOf { week -> week.days.size },
        shownStreakDays = 0,
    ),
)

internal fun planStatus(
    mode: PlanMode,
    nextDay: PlanDayRef?,
    totalDays: Int,
    shownStreakDays: Int,
): PlanStatus = PlanStatus(
    mode = mode,
    nextDay = nextDay,
    todayDay = null,
    totalDays = totalDays,
    readDays = 0,
    // Differs from the shown streak on purpose, so a screen that shows the wrong one fails.
    streakDays = shownStreakDays + 100,
    shownStreakDays = shownStreakDays,
    daysAhead = 0,
    daysBehind = 0,
    daysSinceLastRead = null,
)
