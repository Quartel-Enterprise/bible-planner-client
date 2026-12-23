package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class WatchSyncRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : WatchSyncRepository {
    private val lastSyncKey = longPreferencesKey(LAST_SYNC_KEY)

    override fun observeLastSyncTimestamp(): Flow<Long?> = dataStore.data
        .map { preferences -> preferences[lastSyncKey] }
        .distinctUntilChanged()

    override suspend fun setLastSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences -> preferences[lastSyncKey] = timestamp }
    }

    override suspend fun clearLastSyncTimestamp() {
        dataStore.edit { preferences -> preferences.remove(lastSyncKey) }
    }

    private companion object {
        const val LAST_SYNC_KEY = "watch_last_sync_timestamp"
    }
}
