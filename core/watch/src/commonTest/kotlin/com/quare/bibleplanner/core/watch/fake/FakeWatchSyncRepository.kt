package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchSyncRepository(
    lastSyncTimestamp: Long?,
) : WatchSyncRepository {
    val lastSyncTimestamp = MutableStateFlow(lastSyncTimestamp)

    override fun observeLastSyncTimestamp(): Flow<Long?> = lastSyncTimestamp

    override suspend fun setLastSyncTimestamp(timestamp: Long) {
        lastSyncTimestamp.value = timestamp
    }

    override suspend fun clearLastSyncTimestamp() {
        lastSyncTimestamp.value = null
    }
}
