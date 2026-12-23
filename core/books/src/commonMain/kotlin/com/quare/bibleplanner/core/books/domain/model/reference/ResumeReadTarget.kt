package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.book.BookId

data class ResumeReadTarget(
    val bookId: BookId,
    val chapterNumber: Int,
    val isChapterRead: Boolean,
)
