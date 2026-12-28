package com.quare.bibleplanner.core.provider.measurementprotocol

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class RetryingSendAnalyticsEventTest {
    private val firstWait = 5.seconds
    private val longestWait = 1.minutes
    private val maxAge = 72.hours
    private val start = Instant.fromEpochSeconds(1_700_000_000)
    private val event = AnalyticsEvent(
        name = "watch_connection_failed",
        params = mapOf("attempt" to 1),
        userProperties = mapOf("plan" to "pro"),
        happenedAt = start,
    )
    private val triedEvents = mutableListOf<AnalyticsEvent>()
    private val triedAfter = mutableListOf<Duration>()
    private val isOnline = MutableStateFlow(true)
    private var remainingFailures = 0
    private lateinit var sendEvent: RetryingSendAnalyticsEvent

    @Test
    fun `GIVEN a network WHEN sending an event THEN it is sent only once and at once`() = runTest {
        // Given
        prepareScenario(failures = 0)

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Sent, result)
        assertEquals(listOf(Duration.ZERO), triedAfter)
    }

    @Test
    fun `GIVEN a network that comes back WHEN sending an event THEN the same event is tried until it goes out`() =
        runTest {
            // Given
            prepareScenario(failures = 3)

            // When
            val result = sendEvent(event)

            // Then
            assertEquals(SendAnalyticsEventResult.Sent, result)
            assertEquals(List(size = 4) { event }, triedEvents)
        }

    @Test
    fun `GIVEN a long time offline WHEN sending an event THEN the wait doubles from 5 seconds up to a minute`() =
        runTest {
            // Given
            prepareScenario(failures = 9)

            // When
            sendEvent(event)

            // Then
            assertEquals(
                listOf(5.seconds, 10.seconds, 20.seconds, 40.seconds) +
                    List(size = 5) { longestWait },
                triedAfter.zipWithNext { previous, next -> next - previous },
            )
        }

    @Test
    fun `GIVEN a long wait offline WHEN the network returns THEN the event is tried at once and waits restart`() =
        runTest {
            // Given
            prepareScenario(failures = 6)
            isOnline.value = false
            backgroundScope.launch { sendEvent(event) }
            // The tries are at 0, 5, 15, 35 and 75 seconds, so the next is at 135.
            advanceTimeBy(80.seconds)

            // When
            isOnline.value = true
            runCurrent()
            advanceTimeBy(firstWait)
            runCurrent()

            // Then
            assertEquals(listOf(75.seconds, 80.seconds, 85.seconds), triedAfter.takeLast(3))
        }

    @Test
    fun `GIVEN an event that was retried WHEN another one fails THEN its wait starts at 5 seconds again`() = runTest {
        // Given
        prepareScenario(failures = 3)
        sendEvent(event)
        remainingFailures = 1
        val nextStart = currentTime.milliseconds

        // When
        sendEvent(event.copy(name = "next"))

        // Then
        assertEquals(listOf(nextStart, nextStart + firstWait), triedAfter.takeLast(2))
    }

    @Test
    fun `GIVEN no network for days WHEN sending an event THEN it is given up on once older than 72 hours`() = runTest {
        // Given
        prepareScenario(failures = Int.MAX_VALUE)

        // When
        val result = sendEvent(event)

        // Then
        val givenUpAfter = currentTime.milliseconds
        assertEquals(SendAnalyticsEventResult.Failed, result)
        assertTrue(givenUpAfter > maxAge, "Given up after $givenUpAfter")
        assertTrue(givenUpAfter <= maxAge + longestWait, "Given up after $givenUpAfter")
        assertTrue(triedAfter.last() <= maxAge, "Last tried after ${triedAfter.last()}")
    }

    @Test
    fun `GIVEN an event that is exactly 72 hours old at the retry WHEN sending it THEN it is still tried`() = runTest {
        // Given
        prepareScenario(failures = 1)
        val oldEvent = event.copy(happenedAt = start - maxAge + firstWait)

        // When
        val result = sendEvent(oldEvent)

        // Then
        assertEquals(SendAnalyticsEventResult.Sent, result)
        assertEquals(2, triedEvents.size)
    }

    @Test
    fun `GIVEN an event just over 72 hours old at the retry WHEN sending it THEN it is not tried again`() = runTest {
        // Given
        prepareScenario(failures = 1)
        val oldEvent = event.copy(happenedAt = start - maxAge + firstWait - 1.milliseconds)

        // When
        val result = sendEvent(oldEvent)

        // Then
        assertEquals(SendAnalyticsEventResult.Failed, result)
        assertEquals(1, triedEvents.size)
    }

    @Test
    fun `GIVEN an event already over 72 hours old WHEN sending it THEN it is not tried`() = runTest {
        // Given
        prepareScenario(failures = 0)

        // When
        val result = sendEvent(event.copy(happenedAt = start - maxAge - 1.milliseconds))

        // Then
        assertEquals(SendAnalyticsEventResult.Failed, result)
        assertEquals(emptyList(), triedEvents)
    }

    @Test
    fun `GIVEN an event nothing can send WHEN sending it THEN it is not tried again`() = runTest {
        // Given
        prepareScenario(
            failures = 0,
            lastResult = SendAnalyticsEventResult.Failed,
        )

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Failed, result)
        assertEquals(1, triedEvents.size)
    }

    @Test
    fun `GIVEN an event waiting for its retry WHEN its coroutine is cancelled THEN it is not tried again`() = runTest {
        // Given
        prepareScenario(failures = Int.MAX_VALUE)
        var hasGoneOn = false
        val job = launch {
            sendEvent(event)
            hasGoneOn = true
        }
        runCurrent()

        // When
        job.cancelAndJoin()
        advanceTimeBy(1.hours)

        // Then
        assertEquals(1, triedEvents.size)
        assertFalse(hasGoneOn)
    }

    private fun TestScope.prepareScenario(
        failures: Int,
        lastResult: SendAnalyticsEventResult = SendAnalyticsEventResult.Sent,
    ) {
        remainingFailures = failures
        sendEvent = RetryingSendAnalyticsEvent(
            sendEvent = { event ->
                triedEvents += event
                triedAfter += currentTime.milliseconds
                if (remainingFailures == 0) {
                    lastResult
                } else {
                    remainingFailures--
                    SendAnalyticsEventResult.Unreachable
                }
            },
            clock = VirtualClock(
                start = start,
                scheduler = testScheduler,
            ),
            isOnline = isOnline,
        )
    }
}

// The age of an event has to grow with the virtual time its retries wait for.
@OptIn(ExperimentalCoroutinesApi::class)
private class VirtualClock(
    private val start: Instant,
    private val scheduler: TestCoroutineScheduler,
) : Clock {
    override fun now(): Instant = start + scheduler.currentTime.milliseconds
}
