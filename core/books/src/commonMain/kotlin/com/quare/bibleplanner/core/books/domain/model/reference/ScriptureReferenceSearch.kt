package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.book.BookId

sealed interface ScriptureReferenceSearch {
    data class Passages(
        val passages: List<ScripturePassage>,
    ) : ScriptureReferenceSearch

    data class ChapterNotFound(
        val bookId: BookId,
        val chapterNumber: Int,
        val chapterCount: Int,
    ) : ScriptureReferenceSearch

    data class VerseNotFound(
        val bookId: BookId,
        val chapterNumber: Int,
        val verseNumber: Int,
        val verseCount: Int,
    ) : ScriptureReferenceSearch
}

val ScriptureReferenceSearch.passages: List<ScripturePassage>
    get() = (this as? ScriptureReferenceSearch.Passages)?.passages.orEmpty()
