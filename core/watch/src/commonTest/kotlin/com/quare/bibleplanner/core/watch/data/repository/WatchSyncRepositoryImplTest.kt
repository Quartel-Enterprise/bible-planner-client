package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class WatchSyncRepositoryImplTest {
    private val repository = WatchSyncRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))

    @Test
    fun `GIVEN a watch that never synced WHEN observing the last sync THEN there is none`() = runTest {
        // Given
        val lastSync = repository.observeLastSyncTimestamp()

        // When
        val timestamp = lastSync.first()

        // Then
        assertNull(timestamp)
    }

    @Test
    fun `GIVEN an earlier sync WHEN saving a new one THEN the last sync is the new one`() = runTest {
        // Given
        repository.setLastSyncTimestamp(1_000L)

        // When
        repository.setLastSyncTimestamp(2_000L)

        // Then
        assertEquals(2_000L, repository.observeLastSyncTimestamp().first())
    }
}
