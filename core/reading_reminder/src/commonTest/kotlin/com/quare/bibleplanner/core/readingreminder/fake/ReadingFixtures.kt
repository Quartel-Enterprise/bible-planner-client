package com.quare.bibleplanner.core.readingreminder.fake

import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel

internal fun day(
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

internal fun passage(
    bookId: BookId,
    chapterNumbers: List<Int>,
    isRead: Boolean = false,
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
    isRead = isRead,
    chapterRanges = null,
)

internal fun book(
    bookId: BookId,
    chapterCount: Int,
    readChapters: Set<Int>,
): BookDataModel = BookDataModel(
    id = bookId,
    chapters = (1..chapterCount).map { number ->
        BookChapterModel(
            number = number,
            verses = emptyList(),
            isRead = number in readChapters,
            readUpdatedAt = null,
        )
    },
    isRead = readChapters.size == chapterCount,
    isFavorite = false,
)
