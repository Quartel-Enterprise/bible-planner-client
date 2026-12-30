package com.quare.bibleplanner.core.books.data

import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

internal class InMemoryOwnReadingMarksTest {
    private lateinit var timeSource: TestTimeSource
    private lateinit var ownReadingMarks: InMemoryOwnReadingMarks

    @BeforeTest
    fun setUp() {
        timeSource = TestTimeSource()
        ownReadingMarks = InMemoryOwnReadingMarks(timeSource)
    }

    @Test
    fun `GIVEN nothing marked WHEN asking for a recent mark THEN there is none`() {
        // When
        val hasJustMarked = ownReadingMarks.hasJustMarked()

        // Then
        assertFalse(hasJustMarked)
    }

    @Test
    fun `GIVEN a mark a moment ago WHEN asking for a recent mark THEN there is one`() {
        // Given
        ownReadingMarks.onMarkedRead()
        timeSource += 9.seconds

        // When
        val hasJustMarked = ownReadingMarks.hasJustMarked()

        // Then
        assertTrue(hasJustMarked)
    }

    @Test
    fun `GIVEN a mark a moment ago WHEN a sync is applied THEN there is no recent mark`() {
        // Given
        ownReadingMarks.onMarkedRead()

        // When
        ownReadingMarks.onSyncApplied()

        // Then
        assertFalse(ownReadingMarks.hasJustMarked())
    }

    @Test
    fun `GIVEN an old mark WHEN asking for a recent mark THEN there is none`() {
        // Given
        ownReadingMarks.onMarkedRead()
        timeSource += 10.seconds

        // When
        val hasJustMarked = ownReadingMarks.hasJustMarked()

        // Then
        assertFalse(hasJustMarked)
    }

    @Test
    fun `GIVEN nothing marked in the app WHEN marking outside it THEN there is no recent mark during it nor after`() =
        runTest {
            // Given
            var hadMarkMeanwhile = true

            // When
            ownReadingMarks.markOutsideApp {
                ownReadingMarks.onMarkedRead()
                hadMarkMeanwhile = ownReadingMarks.hasJustMarked()
            }

            // Then
            assertFalse(hadMarkMeanwhile)
            assertFalse(ownReadingMarks.hasJustMarked())
        }

    @Test
    fun `GIVEN a mark outside the app that failed WHEN marking in the app THEN there is a recent mark`() = runTest {
        // Given
        runCatching { ownReadingMarks.markOutsideApp { error("the database is closed") } }

        // When
        ownReadingMarks.onMarkedRead()

        // Then
        assertTrue(ownReadingMarks.hasJustMarked())
    }
}
