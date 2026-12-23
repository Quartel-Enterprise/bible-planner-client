package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import kotlinx.coroutines.flow.Flow

// Why: empty while this device doesn't have the chapter's text in that version.
fun interface ObserveChapterVerses {
    operator fun invoke(chapter: ChapterRef): Flow<List<WatchVerseModel>>
}
