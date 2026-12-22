package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.core.model.book.ChapterRef

internal fun getVerseItemKey(
    chapter: ChapterRef,
    verseNumber: Int,
): String = "verse-${chapter.bookId}-${chapter.chapterNumber}-$verseNumber"
