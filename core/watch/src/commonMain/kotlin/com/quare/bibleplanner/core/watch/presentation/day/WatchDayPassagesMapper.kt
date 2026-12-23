package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.isChapterRead
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper

internal class WatchDayPassagesMapper(
    private val chaptersRangeMapper: ChaptersRangeMapper,
) {
    fun map(
        planDay: DayModel,
        books: List<BookDataModel>,
    ): List<WatchDayPassageModel> = planDay.passages.flatMapIndexed { passageIndex, passage ->
        passage.toRows(
            passageIndex = passageIndex,
            book = books.find { book -> book.id == passage.bookId },
        )
    }

    private fun PassageModel.toRows(
        passageIndex: Int,
        book: BookDataModel?,
    ): List<WatchDayPassageModel> = if (chapters.isEmpty()) {
        listOf(
            WatchDayPassageModel(
                passageIndex = passageIndex,
                chapterIndex = null,
                passage = this,
            ),
        )
    } else {
        chapters.mapIndexed { chapterIndex, chapter ->
            WatchDayPassageModel(
                passageIndex = passageIndex,
                chapterIndex = chapterIndex,
                passage = copy(
                    chapters = listOf(chapter),
                    isRead = book.isChapterRead(chapter),
                    chapterRanges = chaptersRangeMapper.map(listOf(chapter)),
                ),
            )
        }
    }
}
