package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.model.book.BookChapterModel

internal fun chapter(
    number: Int,
    isRead: Boolean,
): BookChapterModel = BookChapterModel(
    number = number,
    verses = emptyList(),
    isRead = isRead,
    readUpdatedAt = null,
)
