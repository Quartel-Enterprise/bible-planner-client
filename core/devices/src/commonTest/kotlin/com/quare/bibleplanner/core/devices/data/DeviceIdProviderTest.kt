package com.quare.bibleplanner.core.devices.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeviceIdProviderTest {
    private val deviceIdKey = stringPreferencesKey("device_installation_id")
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var provider: DeviceIdProvider

    @Test
    fun `GIVEN a stored installation id WHEN reading it THEN returns the stored id`() = runTest {
        // Given
        prepareScenario(storedId = "installation-1")

        // When
        val deviceId = provider.getOrCreate()

        // Then
        assertEquals(
            expected = "installation-1",
            actual = deviceId,
        )
    }

    @Test
    fun `GIVEN no stored installation id WHEN reading it twice THEN creates one id and keeps it`() = runTest {
        // Given
        prepareScenario(storedId = null)

        // When
        val first = provider.getOrCreate()
        val second = provider.getOrCreate()

        // Then
        assertTrue(first.isNotBlank())
        assertEquals(
            expected = first,
            actual = second,
        )
    }

    @Test
    fun `GIVEN no stored installation id WHEN two callers read it at once THEN both get the stored id`() = runTest {
        // Given
        prepareScenario(storedId = null)

        // When
        val deviceIds = List(2) { async { provider.getOrCreate() } }.awaitAll()

        // Then
        val storedId = dataStore.read(deviceIdKey)
        assertEquals(
            expected = listOf(storedId, storedId),
            actual = deviceIds,
        )
    }

    private fun prepareScenario(storedId: String?) {
        val initial = if (storedId == null) emptyPreferences() else preferencesOf(deviceIdKey to storedId)
        dataStore = SuspendingWriteDataStore(FakePreferencesDataStore(initial))
        provider = DeviceIdProvider(dataStore)
    }
}

// Why: the fake writes without suspending, so a second caller could never read before the first one's write lands.
private class SuspendingWriteDataStore(
    private val delegate: DataStore<Preferences>,
) : DataStore<Preferences> by delegate {
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        yield()
        return delegate.updateData(transform)
    }
}
