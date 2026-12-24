package com.quare.bibleplanner.wear

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel

internal fun passage(
    chapterNumber: Int,
    isRead: Boolean = false,
    bookId: BookId = BookId.GEN,
): PassageModel = PassageModel(
    bookId = bookId,
    chapters = listOf(
        ChapterModel(
            number = chapterNumber,
            startVerse = null,
            endVerse = null,
            bookId = bookId,
        ),
    ),
    isRead = isRead,
    chapterRanges = chapterNumber.toString(),
)
