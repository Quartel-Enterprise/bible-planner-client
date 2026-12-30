package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestStoreReviewTest {
    private val timeout = 5.minutes
    private val shownRequests = mutableListOf<StoreRequest>()
    private lateinit var queue: StoreRequestQueue
    private lateinit var requestStoreReview: RequestStoreReview

    @Test
    fun `GIVEN an open screen WHEN asking for a review THEN the app gets one review request`() = runTest {
        // Given
        prepareScenario()

        // When
        ask()

        // Then
        assertIs<StoreRequest.Review>(shownRequests.single())
    }

    @Test
    fun `GIVEN a review asked for before the screen opened WHEN the app answers THEN it was asked for`() = runTest {
        // Given
        prepareScenario(isScreenOpen = false)
        val wasAsked = ask()
        openScreen()

        // When
        answerLast(wasShown = true)

        // Then
        assertTrue(wasAsked.await())
    }

    @Test
    fun `GIVEN a review asked for WHEN the app says the dialog was shown THEN it was asked for`() = runTest {
        // Given
        prepareScenario()
        val wasAsked = ask()

        // When
        answerLast(wasShown = true)

        // Then
        assertTrue(wasAsked.await())
    }

    @Test
    fun `GIVEN a review asked for WHEN the app says no dialog was shown THEN it was not without waiting further`() =
        runTest {
            // Given
            prepareScenario()
            val wasAsked = ask()

            // When
            answerLast(wasShown = false)

            // Then
            assertFalse(wasAsked.await())
            assertEquals(0, currentTime)
        }

    @Test
    fun `GIVEN a review asked for WHEN the app gives an answer of another kind THEN it counts as not shown`() =
        runTest {
            // Given
            prepareScenario()
            val wasAsked = ask()

            // When
            queue.answer(
                StoreAnswer.Key(
                    id = shownRequests.last().id,
                    key = "key-1",
                ),
            )

            // Then
            assertFalse(wasAsked.await())
        }

    @Test
    fun `GIVEN a dialog closed just before the limit WHEN the app answers THEN the review was asked for`() = runTest {
        // Given
        prepareScenario()
        val wasAsked = ask()
        delay(timeout - 1.milliseconds)

        // When
        answerLast(wasShown = true)

        // Then
        assertTrue(wasAsked.await())
    }

    @Test
    fun `GIVEN an app that never answers WHEN asking for a review THEN it counts as shown after the limit`() = runTest {
        // Given
        prepareScenario()

        // When
        val wasAsked = requestStoreReview()

        // Then
        assertTrue(wasAsked)
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a screen that never opens WHEN asking for a review THEN it was not shown after the limit`() = runTest {
        // Given
        prepareScenario(isScreenOpen = false)

        // When
        val wasAsked = requestStoreReview()

        // Then
        assertFalse(wasAsked)
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a review waiting WHEN asking for another THEN it is refused right away without asking the app again`() =
        runTest {
            // Given
            prepareScenario()
            ask()

            // When
            val wasAskedAgain = requestStoreReview()
            runCurrent()

            // Then
            assertFalse(wasAskedAgain)
            assertEquals(0, currentTime)
            assertEquals(1, shownRequests.size)
        }

    @Test
    fun `GIVEN a second review refused WHEN asking for a third while the first waits THEN it is refused too`() =
        runTest {
            // Given
            prepareScenario()
            ask()
            requestStoreReview()

            // When
            val wasAskedAgain = requestStoreReview()
            runCurrent()

            // Then
            assertFalse(wasAskedAgain)
            assertEquals(1, shownRequests.size)
        }

    @Test
    fun `GIVEN a second review refused WHEN the app answers the first THEN the first was asked for`() = runTest {
        // Given
        prepareScenario()
        val wasAsked = ask()
        requestStoreReview()

        // When
        answerLast(wasShown = true)

        // Then
        assertTrue(wasAsked.await())
    }

    @Test
    fun `GIVEN a review already answered WHEN asking for another THEN the app is asked and its answer counts`() =
        runTest {
            // Given
            prepareScenario()
            val previous = ask()
            answerLast(wasShown = false)
            previous.await()

            // When
            val wasAsked = ask()
            answerLast(wasShown = true)

            // Then
            assertTrue(wasAsked.await())
            assertEquals(2, shownRequests.size)
        }

    @Test
    fun `GIVEN a review that timed out WHEN asking for another THEN the app is asked and its answer counts`() =
        runTest {
            // Given
            prepareScenario()
            requestStoreReview()

            // When
            val wasAsked = ask()
            answerLast(wasShown = true)

            // Then
            assertTrue(wasAsked.await())
            assertEquals(2, shownRequests.size)
        }

    @Test
    fun `GIVEN a review whose caller was cancelled WHEN asking for another THEN the app is asked and answers it`() =
        runTest {
            // Given
            prepareScenario()
            ask().cancel()
            runCurrent()

            // When
            val wasAsked = ask()
            answerLast(wasShown = true)

            // Then
            assertTrue(wasAsked.await())
            assertEquals(2, shownRequests.size)
        }

    private fun TestScope.ask(): Deferred<Boolean> {
        val wasAsked = backgroundScope.async { requestStoreReview() }
        runCurrent()
        return wasAsked
    }

    private fun answerLast(wasShown: Boolean) {
        queue.answer(
            StoreAnswer.Review(
                id = shownRequests.last().id,
                wasShown = wasShown,
            ),
        )
    }

    private fun TestScope.openScreen() {
        backgroundScope.launch { queue.requests.collect(shownRequests::add) }
        runCurrent()
    }

    private fun TestScope.prepareScenario(isScreenOpen: Boolean = true) {
        queue = StoreRequestQueue()
        requestStoreReview = RequestStoreReview(queue)
        if (isScreenOpen) openScreen()
    }
}
