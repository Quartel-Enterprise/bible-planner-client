package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.isChapterRead
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel

internal fun DayModel.toPassageRows(books: List<BookDataModel>): List<WatchDayPassageModel> =
    passages.flatMapIndexed { passageIndex, passage ->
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
                chapterRanges = chapter.toRangeLabel(),
            ),
        )
    }
}

private fun ChapterModel.toRangeLabel(): String = if (startVerse != null && endVerse != null) {
    "$number:$startVerse–$endVerse"
} else {
    number.toString()
}
