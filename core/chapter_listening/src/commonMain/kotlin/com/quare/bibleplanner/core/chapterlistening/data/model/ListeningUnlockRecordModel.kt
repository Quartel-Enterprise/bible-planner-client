package com.quare.bibleplanner.core.chapterlistening.data.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

internal data class ListeningUnlockRecordModel(
    val chapter: ChapterLocationModel,
    val source: ListeningUnlockSource,
    val state: ListeningUnlockRecordState,
)
