package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper

internal class WatchListeningDayMapper(
    private val watchDayPassagesMapper: WatchDayPassagesMapper,
) {
    fun map(
        location: PlanDayLocationModel,
        planDay: DayModel,
        books: List<BookDataModel>,
    ): WatchListeningDay {
        val rows = watchDayPassagesMapper.map(
            planDay = planDay,
            books = books,
        )
        val segmentsByRow = rows.map { row -> row to row.toSegments(books) }
        val rowsToHear = segmentsByRow.filterNot { (row, _) -> row.passage.isRead }.ifEmpty { segmentsByRow }
        return WatchListeningDay(
            rows = rows,
            listeningDay = ListeningDayModel(
                location = location,
                segments = rowsToHear.flatMap { (_, segments) -> segments },
            ),
            firstUnreadChapter = rowsToHear
                .firstOrNull()
                ?.second
                ?.firstOrNull()
                ?.chapter,
            rowByLastChapter = segmentsByRow
                .mapNotNull { (row, segments) -> segments.lastOrNull()?.let { segment -> segment.chapter to row } }
                .toMap(),
        )
    }

    private fun WatchDayPassageModel.toSegments(books: List<BookDataModel>): List<ListeningSegmentModel> =
        passage.chapters
            .ifEmpty {
                books
                    .find { book -> book.id == passage.bookId }
                    ?.chapters
                    .orEmpty()
                    .map { chapter ->
                        ChapterModel(
                            number = chapter.number,
                            startVerse = null,
                            endVerse = null,
                            bookId = passage.bookId,
                        )
                    }
            }.map { chapter ->
                ListeningSegmentModel(
                    chapter = ChapterLocationModel(
                        bookId = passage.bookId,
                        chapterNumber = chapter.number,
                    ),
                    startVerse = chapter.startVerse,
                    endVerse = chapter.endVerse,
                )
            }
}
