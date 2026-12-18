package com.quare.bibleplanner.core.search.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class DelayedSearchTrackerTest {
    private val trackDelay: Duration = 1.seconds
    private val justBeforeTrackDelay: Duration = trackDelay - 1.milliseconds
    private val keystrokeGap: Duration = 500.milliseconds
    private val testScope = TestScope()
    private val tracked = mutableListOf<String>()
    private lateinit var tracker: DelayedSearchTracker

    @BeforeTest
    fun setUp() {
        tracker = DelayedSearchTracker(scope = testScope.backgroundScope)
    }

    @Test
    fun `GIVEN a query WHEN a second passes THEN tracks it once`() = testScope.runTest {
        // Given
        type("gen")

        // When
        wait(trackDelay)

        // Then
        assertEquals(listOf("gen"), tracked)
    }

    @Test
    fun `GIVEN a query WHEN less than a second passes THEN does not track yet`() = testScope.runTest {
        // Given
        type("gen")

        // When
        wait(justBeforeTrackDelay)

        // Then
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a query WHEN a different query comes before the second is up THEN restarts the second`() =
        testScope.runTest {
            // Given
            type("ge")
            wait(keystrokeGap)

            // When
            type("gen")
            wait(justBeforeTrackDelay)

            // Then
            assertEquals(emptyList(), tracked)
        }

    @Test
    fun `GIVEN a burst of keystrokes WHEN the typing stops for a second THEN tracks only the last query once`() =
        testScope.runTest {
            // Given
            type("g")
            wait(keystrokeGap)
            type("ge")
            wait(keystrokeGap)
            type("gen")

            // When
            wait(trackDelay * 3)

            // Then
            assertEquals(listOf("gen"), tracked)
        }

    @Test
    fun `GIVEN an empty query WHEN a second passes THEN never tracks`() = testScope.runTest {
        // Given
        type("")

        // When
        wait(trackDelay * 3)

        // Then
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a whitespace query WHEN a second passes THEN never tracks`() = testScope.runTest {
        // Given
        type("   ")

        // When
        wait(trackDelay * 3)

        // Then
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a pending query WHEN the query turns blank THEN drops the pending track`() = testScope.runTest {
        // Given
        type("gen")
        wait(keystrokeGap)

        // When
        type("")
        wait(trackDelay * 3)

        // Then
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a query cleared to blank WHEN the same query is typed again THEN tracks it`() = testScope.runTest {
        // Given
        type("gen")
        wait(trackDelay)
        type("")

        // When
        type("gen")
        wait(trackDelay)

        // Then
        assertEquals(listOf("gen", "gen"), tracked)
    }

    @Test
    fun `GIVEN a pending query WHEN the same query is reported again THEN does not restart the second`() =
        testScope.runTest {
            // Given
            type("gen")
            wait(keystrokeGap)

            // When
            type("gen")
            wait(trackDelay - keystrokeGap)

            // Then
            assertEquals(listOf("gen"), tracked)
        }

    @Test
    fun `GIVEN a tracked query WHEN the same query is reported again THEN does not track it a second time`() =
        testScope.runTest {
            // Given
            type("gen")
            wait(trackDelay)

            // When
            type("gen")
            wait(trackDelay * 3)

            // Then
            assertEquals(listOf("gen"), tracked)
        }

    @Test
    fun `GIVEN a tracked query WHEN the query changes and comes back to it THEN tracks it again`() = testScope.runTest {
        // Given
        type("gen")
        wait(trackDelay)

        // When
        type("ge")
        type("gen")
        wait(trackDelay)

        // Then
        assertEquals(listOf("gen", "gen"), tracked)
    }

    @Test
    fun `GIVEN a pending query WHEN cancelling THEN drops the pending track`() = testScope.runTest {
        // Given
        type("gen")
        wait(keystrokeGap)

        // When
        tracker.cancel()
        wait(trackDelay * 3)

        // Then
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a cancelled pending query WHEN the same query is reported again THEN tracks it`() = testScope.runTest {
        // Given
        type("gen")
        tracker.cancel()

        // When
        type("gen")
        wait(trackDelay)

        // Then
        assertEquals(listOf("gen"), tracked)
    }

    @Test
    fun `GIVEN nothing pending WHEN cancelling and then typing THEN tracks the query normally`() = testScope.runTest {
        // Given
        tracker.cancel()

        // When
        type("gen")
        wait(trackDelay)

        // Then
        assertEquals(listOf("gen"), tracked)
    }

    @Test
    fun `GIVEN a tracked query cancelled afterwards WHEN the same query is reported again THEN tracks it again`() =
        testScope.runTest {
            // Given
            type("gen")
            wait(trackDelay)
            tracker.cancel()

            // When
            type("gen")
            wait(trackDelay)

            // Then
            assertEquals(listOf("gen", "gen"), tracked)
        }

    @Test
    fun `GIVEN a pending query WHEN the screen replaces the text THEN still tracks the pending query`() =
        testScope.runTest {
            // Given
            type("jonax")

            // When
            tracker.onQueryReplaced("Jonah")
            wait(trackDelay)

            // Then
            assertEquals(listOf("jonax"), tracked)
        }

    @Test
    fun `GIVEN a tracked query replaced by the screen WHEN typing the same query again THEN tracks it again`() =
        testScope.runTest {
            // Given
            type("jonax")
            wait(trackDelay)
            tracker.onQueryReplaced("Jonah")

            // When
            type("jonax")
            wait(trackDelay)

            // Then
            assertEquals(listOf("jonax", "jonax"), tracked)
        }

    @Test
    fun `GIVEN text replaced by the screen WHEN the field reports that text THEN does not track it`() =
        testScope.runTest {
            // Given
            tracker.onQueryReplaced("Jonah")

            // When
            type("Jonah")
            wait(trackDelay)

            // Then
            assertEquals(emptyList(), tracked)
        }

    @Test
    fun `GIVEN a pending query WHEN reported again with newer results THEN tracks the newer results once`() =
        testScope.runTest {
            // Given
            tracker.onQueryChange(query = "genezis") { tracked += "not corrected" }

            // When
            tracker.onQueryChange(query = "genezis") { tracked += "corrected" }
            wait(trackDelay)

            // Then
            assertEquals(listOf("corrected"), tracked)
        }

    private fun type(query: String) {
        tracker.onQueryChange(
            query = query,
            track = { tracked += query },
        )
    }

    private fun TestScope.wait(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }
}
