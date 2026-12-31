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

    // Why: a chapter that played stays spent, also when it played offline and the account doesn't know it yet.
    suspend fun markUnlockPlayed(chapter: ChapterLocationModel)

    /*
     * Why: a free unlock whose audio never came stops counting, unless the chapter played or the account counts it. A
     * chapter unlocked with a video stays open instead, so no video is watched twice.
     */
    suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel)

    // Why: a chapter given back that is tried again counts again, so the server is told about it like any other.
    suspend fun reclaimUnlock(chapter: ChapterLocationModel)

    // Why: null when the server can't say (offline, or a server from before the shared free chapter).
    suspend fun fetchAccountStatus(): ListeningDayStatusModel?
}
