package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.usecase.ClearLocalReadingDataUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ClearAllSyncedLocalData
import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository

/*
 * Why: ClearLocalUserData, the phone's, also clears the studies, the chat and the downloads, which need modules the
 * watch doesn't have. The start date is seeded again because the plan can't be read without one. The version goes
 * too, or it would be offered to the next account as a pick of its own.
 */
internal class ClearWatchDataUseCase(
    private val clearLocalReadingData: ClearLocalReadingDataUseCase,
    private val bibleRepository: BibleRepository,
    private val clearAllSyncedLocalData: ClearAllSyncedLocalData,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
    private val watchSyncRepository: WatchSyncRepository,
    private val watchProStatusRepository: WatchProStatusRepository,
) : ClearWatchData {
    override suspend fun invoke() {
        clearLocalReadingData()
        bibleRepository.clearSelectedVersionId()
        clearAllSyncedLocalData()
        ensureDefaultPlanStartDate()
        watchSyncRepository.clearLastSyncTimestamp()
        watchProStatusRepository.clear()
    }
}
