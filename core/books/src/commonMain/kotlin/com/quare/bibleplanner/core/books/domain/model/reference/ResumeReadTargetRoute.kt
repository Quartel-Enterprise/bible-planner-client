package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.route.ReadNavRoute

fun ResumeReadTarget.toReadNavRoute(): ReadNavRoute = ReadNavRoute(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
    isChapterRead = isChapterRead,
    isFromBookDetails = false,
    targetVerseNumbers = emptyList(),
)
