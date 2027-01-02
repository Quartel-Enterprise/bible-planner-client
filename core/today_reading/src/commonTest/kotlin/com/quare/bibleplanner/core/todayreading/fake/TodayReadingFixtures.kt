package com.quare.bibleplanner.core.todayreading.fake

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.WeekPlanModel

internal fun week(
    number: Int,
    days: List<DayModel>,
): WeekPlanModel = WeekPlanModel(
    number = number,
    days = days,
)

internal fun planDay(
    number: Int,
    passages: List<PassageModel>,
): DayModel = DayModel(
    number = number,
    passages = passages,
    isRead = false,
    totalVerses = 0,
    readVerses = 0,
    readTimestamp = null,
    plannedReadDate = null,
    notes = null,
    isToday = false,
)

internal fun chaptersPassage(
    bookId: BookId,
    chapterNumbers: IntRange,
): PassageModel = PassageModel(
    bookId = bookId,
    chapters = chapterNumbers.map { number ->
        ChapterModel(
            number = number,
            startVerse = null,
            endVerse = null,
            bookId = bookId,
        )
    },
    isRead = false,
    chapterRanges = null,
)
