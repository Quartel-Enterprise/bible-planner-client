package com.quare.bibleplanner.core.provider.measurementprotocol

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.first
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
    private val windowsStartedAtKey = longPreferencesKey("windows_analytics_session_started_at")
    private val windowsLastEventAtKey = longPreferencesKey("windows_analytics_session_last_event_at")
    private val clock = FakeClock(Instant.fromEpochSeconds(1_700_000_000))
    private val dataStore = InMemoryPreferencesDataStore()
    private val session = createSession()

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
        val nextId = createSession().loadIdFor(clock.now)

        // Then
        assertEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN an event WHEN the app opens again after 30 minutes THEN another session starts`() = runTest {
        // Given
        val firstId = session.loadIdFor(clock.now)
        clock.now += 31.minutes

        // When
        val nextId = createSession().loadIdFor(clock.now)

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
        val nextId = createSession().loadIdFor(clock.now)

        // Then
        assertEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN a session a Windows install already has on disk WHEN an event follows it soon THEN it goes on`() =
        runTest {
            // Given
            val startedAt = clock.now - 40.minutes
            dataStore.edit { stored ->
                stored[windowsStartedAtKey] = startedAt.toEpochMilliseconds()
                stored[windowsLastEventAtKey] = (clock.now - 10.minutes).toEpochMilliseconds()
            }

            // When
            val id = session.loadIdFor(clock.now)

            // Then
            assertEquals(startedAt.epochSeconds, id)
        }

    @Test
    fun `GIVEN a new Windows install WHEN an event happens THEN its session is stored under the keys of Windows`() =
        runTest {
            // Given
            val happenedAt = clock.now

            // When
            session.loadIdFor(happenedAt)

            // Then
            val stored = dataStore.data.first()
            assertEquals(happenedAt.toEpochMilliseconds(), stored[windowsStartedAtKey])
            assertEquals(happenedAt.toEpochMilliseconds(), stored[windowsLastEventAtKey])
        }

    @Test
    fun `GIVEN a session of Windows WHEN a watch has an event THEN it starts its own and leaves that one alone`() =
        runTest {
            // Given
            val windowsStart = clock.now
            val windowsId = session.loadIdFor(windowsStart)
            clock.now += 5.minutes
            val watchSession = createSession(platform = "watchos")

            // When
            val watchId = watchSession.loadIdFor(clock.now)

            // Then
            val stored = dataStore.data.first()
            assertNotEquals(windowsId, watchId)
            assertEquals(windowsStart.toEpochMilliseconds(), stored[windowsStartedAtKey])
            assertEquals(windowsStart.toEpochMilliseconds(), stored[windowsLastEventAtKey])
        }

    private fun createSession(platform: String = "windows"): AnalyticsSession = AnalyticsSession(
        platform = platform,
        dataStore = dataStore,
    )
}
