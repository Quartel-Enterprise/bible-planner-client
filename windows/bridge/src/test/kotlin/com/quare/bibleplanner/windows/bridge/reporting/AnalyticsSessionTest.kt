package com.quare.bibleplanner.windows.bridge.reporting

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
    private val session = AnalyticsSession(clock)

    @Test
    fun `GIVEN no event yet WHEN getting the id THEN it has only digits`() {
        // Given
        val digits = Regex("""\d+""")

        // When
        val id = session.getId().toString()

        // Then
        assertTrue(digits.matches(id), "The id is '$id'")
    }

    @Test
    fun `GIVEN an event WHEN the next comes exactly 30 minutes later THEN the session is the same`() {
        // Given
        val firstId = session.getId()
        clock.now += timeout

        // When
        val nextId = session.getId()

        // Then
        assertEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN an event WHEN more come every 20 minutes for over an hour THEN the session is the same`() {
        // Given
        val firstId = session.getId()

        // When
        val nextIds = List(size = 5) {
            clock.now += 20.minutes
            session.getId()
        }

        // Then
        assertEquals(setOf(firstId), nextIds.toSet())
    }

    @Test
    fun `GIVEN an event WHEN the next comes over 30 minutes later THEN another session starts`() {
        // Given
        val firstId = session.getId()
        clock.now += timeout + 1.milliseconds

        // When
        val nextId = session.getId()

        // Then
        assertNotEquals(firstId, nextId)
    }

    @Test
    fun `GIVEN a second session WHEN another event follows it soon THEN it stays in the second one`() {
        // Given
        session.getId()
        clock.now += 31.minutes
        val secondId = session.getId()
        clock.now += 10.minutes

        // When
        val nextId = session.getId()

        // Then
        assertEquals(secondId, nextId)
    }
}
