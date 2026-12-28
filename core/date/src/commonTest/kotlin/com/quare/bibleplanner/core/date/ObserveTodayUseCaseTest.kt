package com.quare.bibleplanner.core.date

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveTodayUseCaseTest {
    private val firstDay = LocalDate.parse("2026-03-10")
    private val secondDay = LocalDate.parse("2026-03-11")
    private val maximumDelay = 1.minutes
    private val dates = mutableListOf<LocalDate>()
    private val foregroundStateHolder = AppForegroundStateHolder()
    private var timeZone: TimeZone = TimeZone.UTC

    // Moves the clock without running any delay, as when the process is suspended or the clock is corrected.
    private var clockShift = Duration.ZERO
    private var clockReads = 0
    private lateinit var observeToday: ObserveTodayUseCase

    @Test
    fun `GIVEN the app in the foreground WHEN collecting THEN emits today at once`() = runTest {
        // Given
        prepareScenario(isForeground = true)

        // When
        collectDates()

        // Then
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the app in the background WHEN collecting THEN emits today at once`() = runTest {
        // Given
        prepareScenario(isForeground = false)

        // When
        collectDates()

        // Then
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the app in the foreground WHEN midnight passes THEN emits the new date within a minute`() = runTest {
        // Given
        val untilMidnight = 10.minutes + 30.seconds
        prepareScenario(
            isForeground = true,
            startsAt = "2026-03-10T23:49:30Z",
        )
        collectDates()

        // When
        advance(untilMidnight + maximumDelay)

        // Then
        assertEquals(listOf(firstDay, secondDay), dates)
    }

    @Test
    fun `GIVEN the app in the foreground WHEN several days pass THEN emits each date once`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()

        // When
        advance(3.days)

        // Then
        assertEquals(
            listOf(
                firstDay,
                secondDay,
                LocalDate.parse("2026-03-12"),
                LocalDate.parse("2026-03-13"),
            ),
            dates,
        )
    }

    @Test
    fun `GIVEN the app in the foreground WHEN hours pass on the same day THEN emits nothing new`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()

        // When
        advance(11.hours)

        // Then
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the app never opened WHEN days pass THEN neither reads the clock again nor emits`() = runTest {
        // Given
        prepareScenario(isForeground = false)
        collectDates()
        val readsBefore = clockReads

        // When
        advance(3.days)

        // Then
        assertEquals(readsBefore, clockReads)
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the app sent to the background WHEN days pass THEN neither reads the clock again nor emits`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()
        sendToBackground()
        val readsBefore = clockReads

        // When
        advance(3.days)

        // Then
        assertEquals(readsBefore, clockReads)
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the date changed while suspended WHEN returning THEN emits the new date at once`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()
        sendToBackground()
        clockShift = 1.days

        // When
        returnToForeground()

        // Then
        assertEquals(listOf(firstDay, secondDay), dates)
    }

    @Test
    fun `GIVEN the app back in the foreground WHEN midnight passes THEN emits the new date`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()
        sendToBackground()
        returnToForeground()

        // When
        advance(12.hours + maximumDelay)

        // Then
        assertEquals(listOf(firstDay, secondDay), dates)
    }

    @Test
    fun `GIVEN the same day WHEN going to the background and returning often THEN emits nothing new`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()

        // When
        repeat(5) {
            sendToBackground()
            advance(10.minutes)
            returnToForeground()
            advance(10.minutes)
        }

        // Then
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the first value taken in the background WHEN taking it on another day THEN gets the new date`() =
        runTest {
            // Given
            prepareScenario(isForeground = false)
            val before = observeToday().first()
            clockShift = 1.days

            // When
            val after = observeToday().first()

            // Then
            assertEquals(listOf(firstDay, secondDay), listOf(before, after))
            assertEquals(0L, currentTime)
        }

    @Test
    fun `GIVEN the app in the foreground WHEN the time zone changes the date THEN emits it within a minute`() =
        runTest {
            // Given
            prepareScenario(isForeground = true)
            collectDates()

            // When
            timeZone = UtcOffset(hours = 13).asTimeZone()
            advance(maximumDelay)

            // Then
            assertEquals(listOf(firstDay, secondDay), dates)
        }

    @Test
    fun `GIVEN a time zone with another date set in the background WHEN returning THEN emits it at once`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()
        sendToBackground()
        timeZone = UtcOffset(hours = 13).asTimeZone()

        // When
        returnToForeground()

        // Then
        assertEquals(listOf(firstDay, secondDay), dates)
    }

    @Test
    fun `GIVEN the app in the foreground WHEN the time zone keeps the date THEN emits nothing new`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()

        // When
        timeZone = UtcOffset(hours = -3).asTimeZone()
        advance(maximumDelay)

        // Then
        assertEquals(listOf(firstDay), dates)
    }

    @Test
    fun `GIVEN the app in the foreground WHEN the clock is corrected back THEN emits the earlier date`() = runTest {
        // Given
        prepareScenario(isForeground = true)
        collectDates()

        // When
        clockShift = -1.days
        advance(maximumDelay)

        // Then
        assertEquals(listOf(firstDay, LocalDate.parse("2026-03-09")), dates)
    }

    private fun TestScope.collectDates() {
        backgroundScope.launch { observeToday().collect(dates::add) }
        runCurrent()
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun TestScope.sendToBackground() {
        foregroundStateHolder.onBackgrounded()
        runCurrent()
    }

    private fun TestScope.returnToForeground() {
        foregroundStateHolder.onForegrounded()
        runCurrent()
    }

    private fun TestScope.prepareScenario(
        isForeground: Boolean,
        startsAt: String = "2026-03-10T12:00:00Z",
    ) {
        val start = Instant.parse(startsAt)
        if (isForeground) {
            foregroundStateHolder.onForegrounded()
        }
        observeToday = ObserveTodayUseCase(
            getToday = {
                clockReads++
                (start + currentTime.milliseconds + clockShift).toLocalDateTime(timeZone).date
            },
            appForegroundStateHolder = foregroundStateHolder,
        )
    }
}
