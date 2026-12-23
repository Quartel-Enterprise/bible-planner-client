package com.quare.bibleplanner.core.books.domain.reference

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.model.book.BookDataModel

// Why: applies the chapter and verses typed to a book already found, however its name was spelled.
internal fun BookDataModel.toReferenceSearch(reference: ParsedScriptureReference): ScriptureReferenceSearch =
    toPassage(reference)?.let { passage -> ScriptureReferenceSearch.Passages(listOf(passage)) }
        ?: toNotFound(reference)

internal fun BookDataModel.toPassage(reference: ParsedScriptureReference): ScripturePassage? {
    val chapter = chapters.find { it.number == reference.chapterNumber } ?: return null
    val verseCount = chapter.verses.size
    val startVerse = reference.startVerse
    if (startVerse != null && startVerse !in 1..verseCount) return null
    return ScripturePassage(
        bookId = id,
        chapterNumber = chapter.number,
        startVerse = startVerse,
        endVerse = reference.endVerse?.coerceAtMost(verseCount)?.takeIf { it != startVerse },
        isChapterRead = chapter.isRead,
    )
}

internal fun BookDataModel.toNotFound(reference: ParsedScriptureReference): ScriptureReferenceSearch {
    val chapter = chapters.find { it.number == reference.chapterNumber }
    return if (chapter == null) {
        ScriptureReferenceSearch.ChapterNotFound(
            bookId = id,
            chapterNumber = reference.chapterNumber,
            chapterCount = chapters.size,
        )
    } else {
        ScriptureReferenceSearch.VerseNotFound(
            bookId = id,
            chapterNumber = chapter.number,
            // Why: the chapter exists, so it's the verse that was not found, and a reference reaching here has one.
            verseNumber = reference.startVerse ?: 0,
            verseCount = chapter.verses.size,
        )
    }
}
