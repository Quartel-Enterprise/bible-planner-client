package com.quare.bibleplanner.core.watch.domain.repository

import kotlinx.coroutines.flow.Flow

interface WatchSyncRepository {
    fun observeLastSyncTimestamp(): Flow<Long?>

    suspend fun setLastSyncTimestamp(timestamp: Long)

    suspend fun clearLastSyncTimestamp()
}
