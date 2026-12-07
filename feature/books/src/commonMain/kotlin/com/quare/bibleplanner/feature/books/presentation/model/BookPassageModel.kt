package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: verseText is null for a whole chapter, whose row says which chapter of chapterCount it is instead.
data class BookPassageModel(
    val bookId: BookId,
    val title: String,
    val chapterNumber: Int,
    val chapterCount: Int,
    val startVerse: Int?,
    val endVerse: Int?,
    val isChapterRead: Boolean,
    val verseText: BookPassageVerseText?,
)
