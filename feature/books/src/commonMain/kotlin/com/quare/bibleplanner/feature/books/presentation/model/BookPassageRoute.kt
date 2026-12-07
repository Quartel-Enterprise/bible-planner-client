package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.model.route.ReadNavRoute

// Why: the reader scrolls to and highlights the passage's verses; a whole chapter opens at its top.
internal fun BookPassageModel.toReadNavRoute(): ReadNavRoute {
    val start = startVerse
    return ReadNavRoute(
        bookId = bookId.name,
        chapterNumber = chapterNumber,
        isChapterRead = isChapterRead,
        isFromBookDetails = false,
        targetVerseNumbers = if (start == null) emptyList() else (start..(endVerse ?: start)).toList(),
    )
}
