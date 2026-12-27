package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel

internal fun BookReferenceNoticeModel.toState(): ReferenceNoticeState = when (this) {
    is BookReferenceNoticeModel.ChapterNotFound -> ReferenceNoticeState(
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = null,
        count = chapterCount,
    )

    is BookReferenceNoticeModel.VerseNotFound -> ReferenceNoticeState(
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = verseNumber,
        count = verseCount,
    )
}
