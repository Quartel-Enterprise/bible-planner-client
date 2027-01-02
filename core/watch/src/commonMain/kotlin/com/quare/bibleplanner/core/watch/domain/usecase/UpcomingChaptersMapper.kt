package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.domain.model.WHOLE_BOOK_CHAPTER_NUMBER

private const val DOWNLOADED_DAYS = 2

internal fun SelectedPlanModel.toUpcomingChapters(bibleVersionId: String): List<ChapterRef> {
    val nextDay = status.nextDay ?: return emptyList()
    return weeks
        .flatMap { week -> week.days.map { day -> week.number to day } }
        .dropWhile { (weekNumber, day) -> weekNumber != nextDay.weekNumber || day.number != nextDay.dayNumber }
        .take(DOWNLOADED_DAYS)
        .flatMap { (_, day) -> day.toChapters(bibleVersionId) }
        .distinct()
}

private fun DayModel.toChapters(bibleVersionId: String): List<ChapterRef> = passages.flatMap { passage ->
    passage.chapters
        .map { chapter -> chapter.number }
        .ifEmpty { listOf(WHOLE_BOOK_CHAPTER_NUMBER) }
        .map { chapterNumber ->
            ChapterRef(
                bibleVersionId = bibleVersionId,
                bookId = passage.bookId,
                chapterNumber = chapterNumber,
            )
        }
}
