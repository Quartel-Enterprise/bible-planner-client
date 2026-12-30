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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestStoreKeyTest {
    private val timeout = 20.seconds
    private val shownRequests = mutableListOf<StoreRequest.Key>()
    private lateinit var queue: StoreRequestQueue
    private lateinit var requestStoreKey: RequestStoreKey

    @Test
    fun `GIVEN an open screen WHEN asking for a key THEN the app gets the ticket`() = runTest {
        // Given
        prepareScenario()

        // When
        ask("ticket-1")

        // Then
        assertEquals(listOf("ticket-1"), shownRequests.map(StoreRequest.Key::ticket))
    }

    @Test
    fun `GIVEN a question asked before the screen opens WHEN it opens THEN the app gets the question`() = runTest {
        // Given
        prepareScenario(isScreenOpen = false)
        ask("ticket-1")

        // When
        openScreen()

        // Then
        assertEquals(listOf("ticket-1"), shownRequests.map(StoreRequest.Key::ticket))
    }

    @Test
    fun `GIVEN a question asked before the screen opened WHEN the app answers THEN has the key`() = runTest {
        // Given
        prepareScenario(isScreenOpen = false)
        val key = ask("ticket-1")
        delay(5.seconds)
        openScreen()

        // When
        answerLast("key-1")

        // Then
        assertEquals("key-1", key.await())
    }

    @Test
    fun `GIVEN a question about to time out WHEN the app answers THEN has the key`() = runTest {
        // Given
        prepareScenario()
        val key = ask("ticket-1")
        delay(timeout - 1.milliseconds)

        // When
        answerLast("key-1")

        // Then
        assertEquals("key-1", key.await())
    }

    @Test
    fun `GIVEN a Store without a key WHEN the app answers THEN there is none without waiting further`() = runTest {
        // Given
        prepareScenario()
        val key = ask("ticket-1")

        // When
        answerLast(null)

        // Then
        assertNull(key.await())
        assertEquals(0, currentTime)
    }

    @Test
    fun `GIVEN an app that never answers WHEN asking for a key THEN there is none after the timeout`() = runTest {
        // Given
        prepareScenario()

        // When
        val key = requestStoreKey("ticket-1")

        // Then
        assertNull(key)
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a question that timed out WHEN its answer comes during the next one THEN the next still waits`() =
        runTest {
            // Given
            prepareScenario()
            ask("ticket-1").await()
            val nextKey = ask("ticket-2")

            // When
            queue.answer(
                StoreAnswer.Key(
                    id = shownRequests.first().id,
                    key = "late-key",
                ),
            )
            runCurrent()

            // Then
            assertTrue(nextKey.isActive)
        }

    @Test
    fun `GIVEN a late answer to the question before WHEN the app answers the next one THEN has its key`() = runTest {
        // Given
        prepareScenario()
        ask("ticket-1").await()
        val nextKey = ask("ticket-2")
        queue.answer(
            StoreAnswer.Key(
                id = shownRequests.first().id,
                key = "late-key",
            ),
        )

        // When
        answerLast("key-2")

        // Then
        assertEquals("key-2", nextKey.await())
    }

    @Test
    fun `GIVEN a question that timed out before the screen opens WHEN it opens THEN only the next one is shown`() =
        runTest {
            // Given
            prepareScenario(isScreenOpen = false)
            ask("ticket-1").await()
            ask("ticket-2")

            // When
            openScreen()

            // Then
            assertEquals(listOf("ticket-2"), shownRequests.map(StoreRequest.Key::ticket))
        }

    private fun TestScope.ask(ticket: String): Deferred<String?> {
        val key = async { requestStoreKey(ticket) }
        runCurrent()
        return key
    }

    private fun answerLast(key: String?) {
        queue.answer(
            StoreAnswer.Key(
                id = shownRequests.last().id,
                key = key,
            ),
        )
    }

    private fun TestScope.openScreen() {
        backgroundScope.launch { queue.requests.collect { request -> shownRequests += request as StoreRequest.Key } }
        runCurrent()
    }

    private fun TestScope.prepareScenario(isScreenOpen: Boolean = true) {
        queue = StoreRequestQueue()
        requestStoreKey = RequestStoreKey(queue)
        if (isScreenOpen) openScreen()
    }
}
