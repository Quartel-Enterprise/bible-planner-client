package com.quare.bibleplanner.windows.bridge.reporting

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal class AnalyticsSessionTest {
    private val timeout = 30.minutes
    private val clock = FakeClock(Instant.fromEpochSeconds(1_700_000_000))
    private val dataStore = InMemoryPreferencesDataStore()
    private val session = AnalyticsSession(dataStore)

    @Test
    fun `GIVEN no event yet WHEN getting the id THEN it has only digits`() = runTest {
        // Given
        val digits = Regex("""\d+""")

        // When
        val id = session.loadIdFor(clock.now).toString()

        // Then
        assertTrue(digits.matches(id), "The id is '$id'")
    }

    @Test
    fun `GIVEN an event WHEN the next comes exactly 30 minutes later THEN the session is the same`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += timeout

        // When
        val nextId = session.loadIdFor(clock.now)

        // Then
        assertEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN an event WHEN more come every 20 minutes for over an hour THEN the session is the same`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)

        // When
        val nextIds = List(size = 5) {
            clock.now += 20.minutes
            session.loadIdFor(clock.now)
        }

        // Then
        assertEquals(setOf(firstId), nextIds.toSet())
    }

    @Test
    fun `GIVEN an event WHEN the next comes over 30 minutes later THEN another session starts`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += timeout + 1.milliseconds

        // When
        val nextId = session.loadIdFor(clock.now)

        // Then
        assertNotEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN a second session WHEN another event follows it soon THEN it stays in the second one`() = runTest {
        // Given
        session.loadIdFor(clock.now)
        clock.now += 31.minutes
        val secondId = session.loadIdFor(clock.now)
        clock.now += 10.minutes

        // When
        val nextId = session.loadIdFor(clock.now)

        // Then
        assertEquals(secondId, nextId)
    }

    @Test
    fun `GIVEN an event WHEN the app opens again within 30 minutes THEN the session goes on`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += 29.minutes

        // When
        val nextId = AnalyticsSession(dataStore).loadIdFor(clock.now)

        // Then
        assertEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN an event WHEN the app opens again after 30 minutes THEN another session starts`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += 31.minutes

        // When
        val nextId = AnalyticsSession(dataStore).loadIdFor(clock.now)

        // Then
        assertNotEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN a long session WHEN the app opens again soon after its last event THEN the session goes on`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += 20.minutes
        session.loadIdFor(clock.now)
        clock.now += 20.minutes

        // When
        val nextId = AnalyticsSession(dataStore).loadIdFor(clock.now)

        // Then
        assertEquals(firstId, nextId)
    }
}
