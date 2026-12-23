package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal class SeedWatchContentUseCase(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
) : SeedWatchContent {
    override suspend fun invoke() {
        coroutineScope {
            launch { initializeBooksIfNeeded() }
            launch { ensureDefaultPlanStartDate() }
        }
    }
}
