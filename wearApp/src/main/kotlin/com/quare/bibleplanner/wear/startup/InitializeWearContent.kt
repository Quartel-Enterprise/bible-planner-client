package com.quare.bibleplanner.wear.startup

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

internal class InitializeWearContent(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val observeSync: ObserveSync,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            listOf(
                launch { initializeBooksIfNeeded() },
                launch { ensureDefaultPlanStartDate() },
            ).joinAll()
            scheduleWatchSync()
            // Why: after the book rows exist, so what the server sends has a row to land on.
            observeSync()
        }
    }
}
