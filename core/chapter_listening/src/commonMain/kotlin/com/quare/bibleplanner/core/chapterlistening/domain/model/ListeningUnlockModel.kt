package com.quare.bibleplanner.core.chapterlistening.domain.model

import com.quare.bibleplanner.core.model.book.ChapterLocationModel

data class ListeningUnlockModel(
    val chapter: ChapterLocationModel,
    val source: ListeningUnlockSource,
    // Why: an unlock made here counts for the account only once the server was told about it.
    val isKnownByAccount: Boolean,
)
