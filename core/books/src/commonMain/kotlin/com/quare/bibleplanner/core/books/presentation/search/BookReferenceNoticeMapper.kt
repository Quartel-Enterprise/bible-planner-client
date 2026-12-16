package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.model.book.BookId

// Why: a reference to a chapter or verse the book doesn't have says so, on every screen that searches by reference.
fun ScriptureReferenceSearch.toNoticeOrNull(bookNames: Map<BookId, String>): BookReferenceNoticeModel? = when (this) {
    is ScriptureReferenceSearch.Passages -> null

    is ScriptureReferenceSearch.ChapterNotFound -> BookReferenceNoticeModel.ChapterNotFound(
        bookName = bookNames[bookId] ?: bookId.name,
        chapterNumber = chapterNumber,
        chapterCount = chapterCount,
    )

    is ScriptureReferenceSearch.VerseNotFound -> BookReferenceNoticeModel.VerseNotFound(
        bookName = bookNames[bookId] ?: bookId.name,
        chapterNumber = chapterNumber,
        verseNumber = verseNumber,
        verseCount = verseCount,
    )
}
