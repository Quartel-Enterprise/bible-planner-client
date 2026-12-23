package com.quare.bibleplanner.core.chapterlistening.domain.repository

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

interface ChapterListeningUnlockRepository {
    suspend fun loadTodayUnlocks(): List<ListeningUnlockModel>

    suspend fun loadIsUnlimitedToday(): Boolean

    suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    )

    suspend fun confirmUnlock(chapter: ChapterLocationModel)

    suspend fun removeUnlock(chapter: ChapterLocationModel)

    // Why: null when the server can't say (offline, or a server from before the shared free chapter).
    suspend fun fetchAccountStatus(): ListeningDayStatusModel?
}
