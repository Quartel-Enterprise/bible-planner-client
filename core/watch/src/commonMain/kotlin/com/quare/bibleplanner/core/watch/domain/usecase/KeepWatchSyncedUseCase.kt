package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.flow.filter

internal class KeepWatchSyncedUseCase(
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val scheduleWatchSync: ScheduleWatchSync,
) : KeepWatchSynced {
    // Why: never when the process starts, since a scheduled sync may be what started it, and this one would replace it.
    override suspend fun invoke() {
        appForegroundStateHolder.isForeground
            .filter { isForeground -> isForeground }
            .collect { scheduleWatchSync() }
    }
}
