package com.quare.bibleplanner.feature.read.domain.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

data class ReadNavigationSuggestionModel(
    val bookId: BookId,
    val chapterNumber: Int,
) {
    fun toChapterLocation(): ChapterLocationModel = ChapterLocationModel(
        bookId = bookId,
        chapterNumber = chapterNumber,
    )
}
