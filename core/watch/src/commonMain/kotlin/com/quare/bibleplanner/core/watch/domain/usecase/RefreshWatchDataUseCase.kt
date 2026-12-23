package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import kotlinx.coroutines.flow.first

internal class RefreshWatchDataUseCase(
    private val syncOnce: SyncOnce,
    private val watchAccountRepository: WatchAccountRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : RefreshWatchData {
    // Why: until it is saved as connected, an account that signed in may still find here the data of the previous one.
    override suspend fun invoke(): SyncOnceResult {
        val isConnected = watchAccountRepository.observeState().first() == WatchAccountState.CONNECTED
        if (!isConnected) return SyncOnceResult.NOT_SIGNED_IN
        val result = syncOnce()
        if (result == SyncOnceResult.COMPLETED) {
            watchSyncRepository.setLastSyncTimestamp(currentTimestampProvider.getCurrentTimestamp())
        }
        return result
    }
}
