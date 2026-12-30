package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef

// Why: replaces whatever was selected, where ToggleVerseSelection adds to it; the verses are never empty.
fun interface SelectVerses {
    operator fun invoke(
        chapter: ChapterRef,
        verseNumbers: List<Int>,
    )
}
