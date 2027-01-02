package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.MigratePlanPreferencesToSyncStoreUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.PrepareReadingData

internal class PrepareReadingDataUseCase(
    private val migratePlanPreferencesToSyncStore: MigratePlanPreferencesToSyncStoreUseCase,
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
) : PrepareReadingData {
    // Why: in the app's own order: the preferences an older version left must reach the synced store before they are read.
    override suspend fun invoke() {
        migratePlanPreferencesToSyncStore()
        initializeBooksIfNeeded()
        ensureDefaultPlanStartDate()
    }
}
