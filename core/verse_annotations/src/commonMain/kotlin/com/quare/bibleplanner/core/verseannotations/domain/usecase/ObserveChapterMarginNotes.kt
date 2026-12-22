package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import kotlinx.coroutines.flow.Flow

fun interface ObserveChapterMarginNotes {
    operator fun invoke(chapter: ChapterRef): Flow<List<MarginNote>>
}
