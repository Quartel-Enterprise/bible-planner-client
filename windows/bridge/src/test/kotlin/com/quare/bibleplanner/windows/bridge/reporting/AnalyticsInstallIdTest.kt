package com.quare.bibleplanner.windows.bridge.reporting

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal class AnalyticsInstallIdTest {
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

    private fun createInstallId(dataStore: InMemoryPreferencesDataStore): AnalyticsInstallId = AnalyticsInstallId(
        dataStore = dataStore,
        clock = clock,
    )
}
