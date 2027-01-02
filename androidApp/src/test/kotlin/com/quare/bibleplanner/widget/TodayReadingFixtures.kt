package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import kotlinx.datetime.LocalDate

internal val widgetDay = PlanDayLocationModel(
    weekNumber = 2,
    dayNumber = 3,
    readingPlanType = ReadingPlanType.BOOKS,
)

internal val widgetPassages = listOf(
    PassageModel(
        bookId = BookId.GEN,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = "49-50",
    ),
    PassageModel(
        bookId = BookId.EXO,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = "1",
    ),
)

internal fun dueReading(mode: PlanMode): TodayReadingModel.Due = TodayReadingModel.Due(
    mode = mode,
    day = widgetDay,
    dayIndex = 10,
    totalDays = 364,
    passages = widgetPassages,
    streakDays = 0,
)

internal fun readingDay(
    reading: TodayReadingModel,
    planProgress: Double,
): TodayReadingDayModel = TodayReadingDayModel(
    date = LocalDate.parse("2026-01-10"),
    reading = reading,
    planProgress = planProgress,
)
