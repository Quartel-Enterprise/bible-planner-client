package com.quare.bibleplanner.core.clear.impl.domain

import com.quare.bibleplanner.core.books.domain.usecase.ClearLocalReadingDataUseCase
import com.quare.bibleplanner.core.clear.domain.ClearChapterStudyLocalData
import com.quare.bibleplanner.core.clear.domain.ClearChatLocalData
import com.quare.bibleplanner.core.clear.domain.ClearDayStudyLocalData
import com.quare.bibleplanner.core.clear.domain.ClearEpisodeDownloadsLocalData
import com.quare.bibleplanner.core.clear.domain.ClearLocalUserData
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ClearAllSyncedLocalData
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * Why: wiping synced preferences also drops the plan start date, so it is re-seeded
 * with today only after the synced wipe; the start date must never be empty after logout.
 */
internal class ClearLocalUserDataUseCase(
    private val clearLocalReadingData: ClearLocalReadingDataUseCase,
    private val clearAllSyncedLocalData: ClearAllSyncedLocalData,
    private val clearDayStudyLocalData: ClearDayStudyLocalData,
    private val clearChapterStudyLocalData: ClearChapterStudyLocalData,
    private val clearChatLocalData: ClearChatLocalData,
    private val clearEpisodeDownloadsLocalData: ClearEpisodeDownloadsLocalData,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
) : ClearLocalUserData {
    override suspend fun invoke() {
        coroutineScope {
            launch { clearLocalReadingData() }
            launch { clearDayStudyLocalData() }
            launch { clearChapterStudyLocalData() }
            launch { clearChatLocalData() }
            launch { clearEpisodeDownloadsLocalData() }
            launch {
                clearAllSyncedLocalData()
                ensureDefaultPlanStartDate()
            }
        }
    }
}
