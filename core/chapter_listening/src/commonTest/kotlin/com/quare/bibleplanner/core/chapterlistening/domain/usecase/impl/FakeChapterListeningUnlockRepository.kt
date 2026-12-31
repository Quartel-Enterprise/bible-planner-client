package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

internal class FakeChapterListeningUnlockRepository(
    private val accountStatus: ListeningDayStatusModel? = null,
) : ChapterListeningUnlockRepository {
    var unlocks: List<ListeningUnlockModel> = emptyList()
    var isStorageFailing: Boolean = false
    var isWriteFailing: Boolean = false
    var isUnlimited: Boolean = false
    var statusRequestCount: Int = 0
    private val playedChapters = mutableSetOf<ChapterLocationModel>()
    private val givenBackUnlocks = mutableSetOf<ListeningUnlockModel>()

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> {
        checkStorage()
        return unlocks
    }

    override suspend fun loadIsUnlimitedToday(): Boolean {
        checkStorage()
        return isUnlimited
    }

    override suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ) {
        checkWrite()
        forgetRecordState(chapter)
        unlocks = unlocks + ListeningUnlockModel(
            chapter = chapter,
            source = source,
            isKnownByAccount = false,
        )
    }

    override suspend fun confirmUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        restoreGivenBackUnlock(chapter)
        unlocks = unlocks.map { unlock ->
            if (unlock.chapter == chapter) unlock.copy(isKnownByAccount = true) else unlock
        }
    }

    override suspend fun removeUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        forgetRecordState(chapter)
        unlocks = unlocks.filterNot { unlock -> unlock.chapter == chapter }
    }

    // Why: like the real repository, only a chapter with an unlock stored here can be marked as played.
    override suspend fun markUnlockPlayed(chapter: ChapterLocationModel) {
        checkWrite()
        restoreGivenBackUnlock(chapter)
        if (unlocks.any { unlock -> unlock.chapter == chapter }) playedChapters += chapter
    }

    override suspend fun reclaimUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        restoreGivenBackUnlock(chapter)
    }

    override suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        if (chapter in playedChapters) return
        val givenBack = unlocks.filter { unlock ->
            unlock.chapter == chapter && unlock.source == ListeningUnlockSource.FREE && !unlock.isKnownByAccount
        }
        givenBackUnlocks += givenBack
        unlocks = unlocks - givenBack.toSet()
    }

    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? {
        statusRequestCount++
        return accountStatus
    }

    private fun restoreGivenBackUnlock(chapter: ChapterLocationModel) {
        val restored = givenBackUnlocks.filter { unlock -> unlock.chapter == chapter }
        givenBackUnlocks -= restored.toSet()
        unlocks = unlocks + restored
    }

    // Why: the real repository drops or replaces the whole record, so what was played or given back goes with it.
    private fun forgetRecordState(chapter: ChapterLocationModel) {
        playedChapters -= chapter
        givenBackUnlocks.removeAll { unlock -> unlock.chapter == chapter }
    }

    private fun checkWrite() {
        checkStorage()
        if (isWriteFailing) error("Read-only storage")
    }

    private fun checkStorage() {
        if (isStorageFailing) error("Disk full")
    }
}
