package com.quare.bibleplanner.watch.startup

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

internal class InitializeWatchContent(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
    private val keepWatchSynced: KeepWatchSynced,
    private val observeSync: ObserveSync,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            listOf(
                launch { initializeBooksIfNeeded() },
                launch { ensureDefaultPlanStartDate() },
            ).joinAll()
            // Why: after the book rows exist, so what the server sends has a row to land on.
            launch { keepWatchSynced() }
            launch { observeSync() }
        }
    }
}
