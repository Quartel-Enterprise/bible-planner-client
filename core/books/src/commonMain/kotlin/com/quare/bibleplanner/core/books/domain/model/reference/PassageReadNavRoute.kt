package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.ReadNavRoute

// Why: the reader scrolls to and highlights the passage's verses; a whole chapter opens at its top.
fun createPassageReadNavRoute(
    bookId: BookId,
    chapterNumber: Int,
    startVerse: Int?,
    endVerse: Int?,
    isChapterRead: Boolean,
): ReadNavRoute = ReadNavRoute(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
    isChapterRead = isChapterRead,
    isFromBookDetails = false,
    targetVerseNumbers = if (startVerse == null) emptyList() else (startVerse..(endVerse ?: startVerse)).toList(),
)

fun ScripturePassage.toReadNavRoute(): ReadNavRoute = createPassageReadNavRoute(
    bookId = bookId,
    chapterNumber = chapterNumber,
    startVerse = startVerse,
    endVerse = endVerse,
    isChapterRead = isChapterRead,
)
