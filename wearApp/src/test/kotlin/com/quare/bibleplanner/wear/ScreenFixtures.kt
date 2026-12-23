package com.quare.bibleplanner.wear

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel

internal fun passage(
    chapterNumber: Int,
    isRead: Boolean = false,
): PassageModel = PassageModel(
    bookId = BookId.GEN,
    chapters = listOf(
        ChapterModel(
            number = chapterNumber,
            startVerse = null,
            endVerse = null,
            bookId = BookId.GEN,
        ),
    ),
    isRead = isRead,
    chapterRanges = chapterNumber.toString(),
)
