package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository

internal class RefreshWatchDataUseCase(
    private val syncOnce: SyncOnce,
    private val watchSyncRepository: WatchSyncRepository,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : RefreshWatchData {
    override suspend fun invoke(): SyncOnceResult {
        val result = syncOnce()
        if (result == SyncOnceResult.COMPLETED) {
            watchSyncRepository.setLastSyncTimestamp(currentTimestampProvider.getCurrentTimestamp())
        }
        return result
    }
}
