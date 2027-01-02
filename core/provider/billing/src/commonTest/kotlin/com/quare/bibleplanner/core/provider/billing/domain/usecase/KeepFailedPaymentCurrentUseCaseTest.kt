package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepFailedPaymentCurrentUseCaseTest {
    private val refreshInterval = 5.minutes
    private val refreshTimes = mutableListOf<Duration>()

    // Why: a shared flow, unlike a state one, also tells a failure that is still there again.
    private val hasFailedPayment = MutableSharedFlow<Boolean>(replay = 1)
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder

    @Test
    fun `GIVEN an app in the foreground WHEN the payment fails THEN asks at once`() = runTest {
        // Given
        prepareScenario(
            isFailed = false,
            isForeground = true,
        )

        // When
        emitFailedPayment(true)

        // Then
        assertEquals(listOf(Duration.ZERO), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN ten minutes pass THEN asks every five minutes`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = true,
        )

        // When
        advance(refreshInterval * 2)

        // Then
        assertEquals(listOf(Duration.ZERO, refreshInterval, refreshInterval * 2), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN less than five minutes pass THEN asks nothing more`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = true,
        )

        // When
        advance(refreshInterval - 1.milliseconds)

        // Then
        assertEquals(listOf(Duration.ZERO), refreshTimes)
    }

    @Test
    fun `GIVEN no failed payment WHEN the app comes back and a day passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            isFailed = false,
            isForeground = true,
        )

        // When
        appForegroundStateHolder.onReturned()
        advance(1.days)

        // Then
        assertEquals(emptyList(), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment in the background WHEN a day passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = false,
        )

        // When
        advance(1.days)

        // Then
        assertEquals(emptyList(), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN the app goes to the background THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = true,
        )

        // When
        appForegroundStateHolder.onBackgrounded()
        advance(1.days)

        // Then
        assertEquals(listOf(Duration.ZERO), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment in the background WHEN the app comes to the foreground THEN asks at once`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = false,
        )
        advance(2.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(listOf(2.minutes), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN the person comes back to the window THEN asks at once`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = true,
        )
        advance(2.minutes)

        // When
        appForegroundStateHolder.onReturned()
        runCurrent()

        // Then
        assertEquals(listOf(Duration.ZERO, 2.minutes), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN it goes through THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            isFailed = true,
            isForeground = true,
        )

        // When
        emitFailedPayment(false)
        advance(1.days)

        // Then
        assertEquals(listOf(Duration.ZERO), refreshTimes)
    }

    @Test
    fun `GIVEN a failed payment WHEN an answer still tells it failed THEN waits the five minutes to ask again`() =
        runTest {
            // Given
            prepareScenario(
                isFailed = true,
                isForeground = true,
            )

            // When
            emitFailedPayment(true)

            // Then
            assertEquals(listOf(Duration.ZERO), refreshTimes)
        }

    private suspend fun TestScope.emitFailedPayment(isFailed: Boolean) {
        hasFailedPayment.emit(isFailed)
        runCurrent()
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private suspend fun TestScope.prepareScenario(
        isFailed: Boolean,
        isForeground: Boolean,
    ) {
        appForegroundStateHolder = AppForegroundStateHolder().apply { if (isForeground) onForegrounded() }
        val keepFailedPaymentCurrent = KeepFailedPaymentCurrentUseCase(appForegroundStateHolder)
        backgroundScope.launch {
            keepFailedPaymentCurrent(
                hasFailedPayment = hasFailedPayment,
                refresh = { refreshTimes += currentTime.milliseconds },
            )
        }
        emitFailedPayment(isFailed)
    }
}
