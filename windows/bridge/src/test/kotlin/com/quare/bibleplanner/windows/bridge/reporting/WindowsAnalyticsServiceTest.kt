package com.quare.bibleplanner.windows.bridge.reporting

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class WindowsAnalyticsServiceTest {
    private val start = Instant.fromEpochSeconds(1_700_000_000)
    private val clock = FakeClock(start)
    private val sentEvents = mutableListOf<AnalyticsEvent>()
    private lateinit var service: WindowsAnalyticsService

    @Test
    fun `GIVEN a service WHEN logging an event THEN sends its name and params`() = runTest {
        // Given
        prepareScenario()

        // When
        service.logEvent(
            name = "chapter_read",
            params = mapOf("chapter" to 3),
        )
        runCurrent()

        // Then
        val event = sentEvents.single()
        assertEquals("chapter_read", event.name)
        assertEquals(mapOf<String, Any>("chapter" to 3), event.params)
        assertEquals(emptyMap(), event.userProperties)
    }

    @Test
    fun `GIVEN a first event that takes long to send WHEN logging more THEN they are sent in the order logged`() =
        runTest {
            // Given
            prepareScenario(
                sendingTimes = mapOf(
                    "first" to 5.seconds,
                    "second" to 1.seconds,
                ),
            )

            // When
            listOf("first", "second", "third").forEach(::logEvent)
            advanceTimeBy(10.seconds)

            // Then
            assertEquals(listOf("first", "second", "third"), sentEvents.map(AnalyticsEvent::name))
        }

    @Test
    fun `GIVEN an event waiting to be sent WHEN a property changes THEN it keeps the value it was logged with`() =
        runTest {
            // Given
            prepareScenario()
            setPlan("free")
            logEvent("before")

            // When
            setPlan("pro")
            logEvent("after")
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    mapOf("plan" to "free"),
                    mapOf("plan" to "pro"),
                ),
                sentEvents.map(AnalyticsEvent::userProperties),
            )
        }

    @Test
    fun `GIVEN two properties WHEN setting one to null THEN the next events carry only the other`() = runTest {
        // Given
        prepareScenario()
        setPlan("pro")
        service.setUserProperty(
            name = "language",
            value = "pt",
        )

        // When
        setPlan(null)
        logEvent("event")
        runCurrent()

        // Then
        assertEquals(mapOf("language" to "pt"), sentEvents.single().userProperties)
    }

    @Test
    fun `GIVEN an event waiting to be sent WHEN it is sent later THEN it carries when it was logged`() = runTest {
        // Given
        prepareScenario()
        logEvent("event")

        // When
        clock.now += 5.minutes
        runCurrent()

        // Then
        assertEquals(start, sentEvents.single().happenedAt)
    }

    @Test
    fun `GIVEN events waiting to be sent WHEN finishing THEN waits until all of them went`() = runTest {
        // Given
        prepareScenario(
            sendingTimes = mapOf(
                "first" to 1.seconds,
                "second" to 1.seconds,
            ),
        )
        listOf("first", "second").forEach(::logEvent)

        // When
        service.finish()

        // Then
        assertEquals(listOf("first", "second"), sentEvents.map(AnalyticsEvent::name))
    }

    @Test
    fun `GIVEN a finished service WHEN logging an event THEN it is left out without a failure`() = runTest {
        // Given
        prepareScenario()
        service.finish()

        // When
        logEvent("late")
        runCurrent()

        // Then
        assertEquals(emptyList(), sentEvents)
    }

    @Test
    fun `GIVEN a service WHEN getting the app instance id THEN there is none`() = runTest {
        // Given
        prepareScenario()

        // When
        val appInstanceId = service.getAppInstanceId()

        // Then
        assertNull(appInstanceId)
    }

    private fun logEvent(name: String) {
        service.logEvent(
            name = name,
            params = emptyMap(),
        )
    }

    private fun setPlan(value: String?) {
        service.setUserProperty(
            name = "plan",
            value = value,
        )
    }

    private fun TestScope.prepareScenario(sendingTimes: Map<String, Duration> = emptyMap()) {
        service = WindowsAnalyticsService(
            clock = clock,
            sendEvent = { event ->
                sendingTimes[event.name]?.let { time -> delay(time) }
                sentEvents += event
            },
            scope = backgroundScope,
        )
    }
}
