package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel

private const val DOWNLOADED_DAYS = 2

// Why: a book the plan lists with no chapters has a single one.
internal fun WatchPlanModel.toUpcomingChapters(bibleVersionId: String): List<ChapterRef> {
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
        .ifEmpty { listOf(1) }
        .map { chapterNumber ->
            ChapterRef(
                bibleVersionId = bibleVersionId,
                bookId = passage.bookId,
                chapterNumber = chapterNumber,
            )
        }
}
