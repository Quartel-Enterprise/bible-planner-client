package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.book.BookId

data class ScripturePassage(
    val bookId: BookId,
    val chapterNumber: Int,
    val startVerse: Int?,
    val endVerse: Int?,
    val isChapterRead: Boolean,
)
