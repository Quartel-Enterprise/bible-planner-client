package com.quare.bibleplanner.core.review.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class ReviewSessionTest {
    private val timeAwayToEndVisit = 30.minutes
    private var now = OPENED_AT
    private lateinit var session: ReviewSession

    @Test
    fun `GIVEN the app just opened WHEN nothing got in the way THEN the visit starts now without interruptions`() {
        // Given
        prepareScenario(isInterrupted = false)

        // When
        val isInterrupted = session.isInterrupted

        // Then
        assertFalse(isInterrupted)
        assertEquals(OPENED_AT, session.startedAt)
    }

    @Test
    fun `GIVEN a calm visit WHEN something gets in the way THEN the visit is interrupted`() {
        // Given
        prepareScenario(isInterrupted = false)

        // When
        session.onInterrupted()

        // Then
        assertTrue(session.isInterrupted)
    }

    @Test
    fun `GIVEN an interrupted visit WHEN coming back just under 30 minutes later THEN the same visit continues`() {
        // Given
        prepareScenario(isInterrupted = true)

        // When
        leaveFor(timeAwayToEndVisit - 1.minutes)

        // Then
        assertTrue(session.isInterrupted)
        assertEquals(OPENED_AT, session.startedAt)
    }

    @Test
    fun `GIVEN an interrupted visit WHEN coming back 30 minutes later THEN a new calm visit starts`() {
        // Given
        prepareScenario(isInterrupted = true)

        // When
        leaveFor(timeAwayToEndVisit)

        // Then
        assertFalse(session.isInterrupted)
        assertEquals(now, session.startedAt)
    }

    @Test
    fun `GIVEN a short absence WHEN leaving again for a short while THEN only the last absence counts`() {
        // Given
        prepareScenario(isInterrupted = true)
        leaveFor(20.minutes)

        // When
        leaveFor(20.minutes)

        // Then
        assertTrue(session.isInterrupted)
        assertEquals(OPENED_AT, session.startedAt)
    }

    @Test
    fun `GIVEN hours of use after an absence WHEN the foreground is reported again THEN the visit continues`() {
        // Given
        prepareScenario(isInterrupted = true)
        leaveFor(1.minutes)
        now += 2.hours.inWholeMilliseconds

        // When
        session.onForegrounded()

        // Then
        assertTrue(session.isInterrupted)
        assertEquals(OPENED_AT, session.startedAt)
    }

    @Test
    fun `GIVEN a new visit after a long absence WHEN something gets in the way THEN that visit is interrupted too`() {
        // Given
        prepareScenario(isInterrupted = true)
        leaveFor(timeAwayToEndVisit)

        // When
        session.onInterrupted()

        // Then
        assertTrue(session.isInterrupted)
    }

    @Test
    fun `GIVEN a long absence WHEN the background is reported twice THEN a new calm visit starts`() {
        // Given
        prepareScenario(isInterrupted = true)
        session.onBackgrounded()
        now += timeAwayToEndVisit.inWholeMilliseconds

        // When
        session.onBackgrounded()
        session.onForegrounded()

        // Then
        assertFalse(session.isInterrupted)
        assertEquals(now, session.startedAt)
    }

    private fun leaveFor(timeAway: Duration) {
        session.onBackgrounded()
        now += timeAway.inWholeMilliseconds
        session.onForegrounded()
    }

    private fun prepareScenario(isInterrupted: Boolean) {
        session = ReviewSession { now }
        if (isInterrupted) session.onInterrupted()
    }

    private companion object {
        const val OPENED_AT = 1_000_000_000_000L
    }
}
