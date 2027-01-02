package com.quare.bibleplanner.core.todayreading.fake

import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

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
