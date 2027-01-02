package com.quare.bibleplanner.core.plan.testing

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import kotlinx.datetime.LocalDate

fun week(
    number: Int,
    days: List<DayModel>,
): WeekPlanModel = WeekPlanModel(
    number = number,
    days = days,
)

fun planDay(
    number: Int,
    passages: List<PassageModel>,
    plannedReadDate: LocalDate? = null,
): DayModel = DayModel(
    number = number,
    passages = passages,
    isRead = false,
    totalVerses = 0,
    readVerses = 0,
    readTimestamp = null,
    plannedReadDate = plannedReadDate,
    notes = null,
    isToday = false,
)

fun chaptersPassage(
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
