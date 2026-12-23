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
        unlocks = unlocks + ListeningUnlockModel(
            chapter = chapter,
            source = source,
            isKnownByAccount = false,
        )
    }

    override suspend fun confirmUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        unlocks = unlocks.map { unlock ->
            if (unlock.chapter == chapter) unlock.copy(isKnownByAccount = true) else unlock
        }
    }

    override suspend fun removeUnlock(chapter: ChapterLocationModel) {
        checkWrite()
        unlocks = unlocks.filterNot { unlock -> unlock.chapter == chapter }
    }

    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? {
        statusRequestCount++
        return accountStatus
    }

    private fun checkWrite() {
        checkStorage()
        if (isWriteFailing) error("Read-only storage")
    }

    private fun checkStorage() {
        if (isStorageFailing) error("Disk full")
    }
}
