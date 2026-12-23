package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PassageModel

// Why: the plan may split a chapter between two days, and only this day's verses are heard and counted as read.
internal fun PassageModel.toListeningSegment(): ListeningSegmentModel {
    val chapter = chapters.singleOrNull()
    return ListeningSegmentModel(
        chapter = ChapterLocationModel(
            bookId = bookId,
            chapterNumber = toChapterNumber(),
        ),
        startVerse = chapter?.startVerse,
        endVerse = chapter?.endVerse,
    )
}
