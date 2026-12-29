package com.quare.bibleplanner.core.provider.measurementprotocol

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal class AnalyticsInstallIdTest {
    private val windowsKey = stringPreferencesKey("windows_analytics_install_id")
    private val clock = FakeClock(Instant.fromEpochSeconds(1_700_000_000))
    private val dataStore = InMemoryPreferencesDataStore()
    private val installId = createInstallId(dataStore)
    private val otherInstance = createInstallId(dataStore)
    private val otherInstall = createInstallId(InMemoryPreferencesDataStore())

    @Test
    fun `GIVEN a new install WHEN reading the id THEN it is a positive int and the seconds of the read`() = runTest {
        // Given
        val format = Regex("""([1-9]\d*)\.(\d+)""")

        // When
        val id = installId.load()

        // Then
        val match = format.matchEntire(id) ?: error("The id is '$id'")
        val (random, seconds) = match.destructured
        assertTrue(random.toLong() in 1..Int.MAX_VALUE, "The random part is '$random'")
        assertEquals("1700000000", seconds)
    }

    @Test
    fun `GIVEN an id already made WHEN reading it days later THEN it is the same`() = runTest {
        // Given
        val firstId = installId.load()
        clock.now += 3.days

        // When
        val laterId = installId.load()

        // Then
        assertEquals(firstId, laterId)
    }

    @Test
    fun `GIVEN an id already made WHEN another instance reads it days later THEN it is the same`() = runTest {
        // Given
        val firstId = installId.load()
        clock.now += 3.days

        // When
        val otherId = otherInstance.load()

        // Then
        assertEquals(firstId, otherId)
    }

    @Test
    fun `GIVEN a new install WHEN two first reads happen at once THEN both get the id that stays`() = runTest {
        // Given
        val instances = listOf(installId, otherInstance)

        // When
        val ids = instances.map { instance -> async { instance.load() } }.awaitAll()

        // Then
        assertEquals(setOf(installId.load()), ids.toSet())
    }

    @Test
    fun `GIVEN two installs WHEN both read their id at the same second THEN the ids differ`() = runTest {
        // Given
        val firstId = installId.load()

        // When
        val otherId = otherInstall.load()

        // Then
        assertNotEquals(firstId, otherId)
    }

    @Test
    fun `GIVEN an id a Windows install already has on disk WHEN reading it THEN it is that one`() = runTest {
        // Given
        dataStore.edit { stored -> stored[windowsKey] = "123.1600000000" }

        // When
        val id = installId.load()

        // Then
        assertEquals("123.1600000000", id)
    }

    @Test
    fun `GIVEN a new Windows install WHEN reading the id THEN it is stored under the key of Windows`() = runTest {
        // Given
        val stored = dataStore.data

        // When
        val id = installId.load()

        // Then
        assertEquals(id, stored.first()[windowsKey])
    }

    @Test
    fun `GIVEN an id of Windows WHEN a watch reads its own THEN it makes another and leaves that one alone`() =
        runTest {
            // Given
            val windowsId = installId.load()
            val watchInstallId = createInstallId(
                dataStore = dataStore,
                platform = "watchos",
            )

            // When
            val watchId = watchInstallId.load()

            // Then
            assertNotEquals(windowsId, watchId)
            assertEquals(windowsId, dataStore.data.first()[windowsKey])
        }

    private fun createInstallId(
        dataStore: InMemoryPreferencesDataStore,
        platform: String = "windows",
    ): AnalyticsInstallId = AnalyticsInstallId(
        platform = platform,
        dataStore = dataStore,
        clock = clock,
    )
}
