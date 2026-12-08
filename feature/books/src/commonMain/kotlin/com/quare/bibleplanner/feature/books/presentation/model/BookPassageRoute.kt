package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.domain.model.reference.createPassageReadNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute

internal fun BookPassageModel.toReadNavRoute(): ReadNavRoute = createPassageReadNavRoute(
    bookId = bookId,
    chapterNumber = chapterNumber,
    startVerse = startVerse,
    endVerse = endVerse,
    isChapterRead = isChapterRead,
)
