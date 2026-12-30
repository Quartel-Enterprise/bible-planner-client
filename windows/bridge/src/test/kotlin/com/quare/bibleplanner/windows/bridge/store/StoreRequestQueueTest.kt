package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
internal class StoreRequestQueueTest {
    private val farBeyondAnyLimit = 1.days
    private val shownRequests = mutableListOf<StoreRequest>()
    private lateinit var queue: StoreRequestQueue

    @Test
    fun `GIVEN two requests of the same kind waiting WHEN answered in reverse order THEN each gets its own answer`() =
        runTest {
            // Given
            prepareScenario()
            val first = requestKey("ticket-1")
            val second = requestKey("ticket-2")
            val (firstId, secondId) = shownRequests.map(StoreRequest::id)
            val firstAnswer = createKeyAnswer(firstId)
            val secondAnswer = createKeyAnswer(secondId)

            // When
            queue.answer(secondAnswer)
            queue.answer(firstAnswer)

            // Then
            assertEquals(firstAnswer, first.await())
            assertEquals(secondAnswer, second.await())
        }

    @Test
    fun `GIVEN two requests of different kinds waiting WHEN answered in reverse order THEN each gets its own answer`() =
        runTest {
            // Given
            prepareScenario()
            val key = requestKey("ticket-1")
            val review = requestReview()
            val (keyId, reviewId) = shownRequests.map(StoreRequest::id)
            val keyAnswer = createKeyAnswer(keyId)
            val reviewAnswer = createReviewAnswer(reviewId)

            // When
            queue.answer(reviewAnswer)
            queue.answer(keyAnswer)

            // Then
            assertEquals(keyAnswer, key.await())
            assertEquals(reviewAnswer, review.await())
        }

    @Test
    fun `GIVEN two requests waiting WHEN the app answers one THEN the other still waits`() = runTest {
        // Given
        prepareScenario()
        val key = requestKey("ticket-1")
        requestReview()

        // When
        queue.answer(createReviewAnswer(shownRequests.last().id))
        runCurrent()

        // Then
        assertTrue(key.isActive)
    }

    @Test
    fun `GIVEN requests of each kind made before the screen opens WHEN it opens THEN the app gets them in order`() =
        runTest {
            // Given
            prepareScenario(isScreenOpen = false)
            requestKey("ticket-1")
            requestReview()

            // When
            openScreen()

            // Then
            val (keyId, reviewId) = shownRequests.map(StoreRequest::id)
            assertEquals(
                listOf(
                    StoreRequest.Key(
                        id = keyId,
                        ticket = "ticket-1",
                    ),
                    StoreRequest.Review(id = reviewId),
                ),
                shownRequests,
            )
        }

    @Test
    fun `GIVEN a request cancelled before the screen opens WHEN it opens THEN only the one still waiting is shown`() =
        runTest {
            // Given
            prepareScenario(isScreenOpen = false)
            requestReview().cancel()
            requestKey("ticket-1")

            // When
            openScreen()

            // Then
            assertIs<StoreRequest.Key>(shownRequests.single())
        }

    @Test
    fun `GIVEN a request waiting WHEN the app answers an unknown id THEN it still waits`() = runTest {
        // Given
        prepareScenario()
        val key = requestKey("ticket-1")
        val unknownId = shownRequests.last().id + 1

        // When
        queue.answer(createKeyAnswer(unknownId))
        runCurrent()

        // Then
        assertTrue(key.isActive)
    }

    @Test
    fun `GIVEN a finished request WHEN it is answered again THEN the next one still waits`() = runTest {
        // Given
        prepareScenario()
        val finished = requestKey("ticket-1")
        val finishedId = shownRequests.last().id
        queue.answer(createKeyAnswer(finishedId))
        finished.await()
        val next = requestKey("ticket-2")

        // When
        queue.answer(createKeyAnswer(finishedId))
        runCurrent()

        // Then
        assertTrue(next.isActive)
    }

    @Test
    fun `GIVEN a request cancelled after the app saw it WHEN the app answers it THEN the next one still waits`() =
        runTest {
            // Given
            prepareScenario()
            requestReview().cancel()
            val next = requestReview()

            // When
            queue.answer(createReviewAnswer(shownRequests.first().id))
            runCurrent()

            // Then
            assertTrue(next.isActive)
        }

    @Test
    fun `GIVEN an app that never answers WHEN a day goes by THEN the request still waits`() = runTest {
        // Given
        prepareScenario()
        val review = requestReview()

        // When
        delay(farBeyondAnyLimit)

        // Then
        assertTrue(review.isActive)
    }

    private fun TestScope.requestKey(ticket: String): Deferred<StoreAnswer> = request { id ->
        StoreRequest.Key(
            id = id,
            ticket = ticket,
        )
    }

    private fun TestScope.requestReview(): Deferred<StoreAnswer> = request(StoreRequest::Review)

    // In the background, since a request nobody answers waits forever and would keep the test from ending.
    private fun TestScope.request(createRequest: (id: Int) -> StoreRequest): Deferred<StoreAnswer> {
        val answer = backgroundScope.async { queue.request(createRequest = createRequest) }
        runCurrent()
        return answer
    }

    private fun createKeyAnswer(id: Int): StoreAnswer = StoreAnswer.Key(
        id = id,
        key = "key-of-$id",
    )

    private fun createReviewAnswer(id: Int): StoreAnswer = StoreAnswer.Review(
        id = id,
        wasShown = true,
    )

    private fun TestScope.openScreen() {
        backgroundScope.launch { queue.requests.collect(shownRequests::add) }
        runCurrent()
    }

    private fun TestScope.prepareScenario(isScreenOpen: Boolean = true) {
        queue = StoreRequestQueue()
        if (isScreenOpen) openScreen()
    }
}
