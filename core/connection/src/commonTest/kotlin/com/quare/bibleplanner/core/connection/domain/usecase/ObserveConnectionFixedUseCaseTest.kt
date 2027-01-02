package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

internal class ObserveConnectionFixedUseCaseTest {
    private val isOnline = MutableStateFlow(true)
    private val trouble = MutableStateFlow<ConnectionTrouble?>(null)
    private val firstCheckDelay = 10.seconds
    private var checkResult: Result<Unit> = Result.failure(IllegalStateException("504"))
    private var fixedCount = 0

    @Test
    fun `GIVEN a server failure WHEN the trouble ends THEN tells it is fixed once`() = runTest {
        // Given
        prepareScenario(ConnectionFailureCause.SERVER)

        // When
        trouble.value = ConnectionTrouble(
            cause = ConnectionFailureCause.SERVER,
            lastAttemptAtMillis = null,
        )
        trouble.value = null

        // Then
        assertEquals(1, fixedCount)
    }

    @Test
    fun `GIVEN a failure with no trouble seen WHEN nothing changes THEN tells nothing`() = runTest {
        // Given
        prepareScenario(ConnectionFailureCause.SERVER)

        // When
        runCurrent()

        // Then
        assertEquals(0, fixedCount)
    }

    @Test
    fun `GIVEN an offline failure WHEN the network comes back THEN tells it is fixed`() = runTest {
        // Given
        isOnline.value = false
        prepareScenario(ConnectionFailureCause.OFFLINE)

        // When
        isOnline.value = true

        // Then
        assertEquals(1, fixedCount)
    }

    @Test
    fun `GIVEN a page standing still WHEN the server answers a check THEN tells it is fixed`() = runTest {
        // Given
        prepareScenario(ConnectionFailureCause.SERVER)
        advanceTimeBy(firstCheckDelay + 1.seconds)
        val countWhileDown = fixedCount

        // When
        checkResult = Result.success(Unit)
        advanceTimeBy(firstCheckDelay * 2)
        runCurrent()

        // Then
        assertEquals(0, countWhileDown)
        assertEquals(1, fixedCount)
    }

    @Test
    fun `GIVEN a costly retry WHEN only its own request fails THEN never repeats it`() = runTest {
        // Given
        prepareScenario(
            cause = ConnectionFailureCause.SERVER,
            isRetryCostly = true,
        )
        checkResult = Result.success(Unit)

        // When
        advanceTimeBy(1.hours)

        // Then
        assertEquals(0, fixedCount)
    }

    @Test
    fun `GIVEN a costly retry WHEN the server fails and comes back THEN tells it is fixed`() = runTest {
        // Given
        prepareScenario(
            cause = ConnectionFailureCause.SERVER,
            isRetryCostly = true,
        )
        advanceTimeBy(firstCheckDelay + 1.seconds)

        // When
        checkResult = Result.success(Unit)
        advanceTimeBy(firstCheckDelay * 2)
        runCurrent()

        // Then
        assertEquals(1, fixedCount)
    }

    private fun TestScope.prepareScenario(
        cause: ConnectionFailureCause,
        isRetryCostly: Boolean = false,
    ) {
        val observeConnectionFixed = ObserveConnectionFixedUseCase(
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            observeConnectionTrouble = { trouble },
            checkConnection = { checkResult },
        )
        observeConnectionFixed(
            cause = cause,
            isRetryCostly = isRetryCostly,
        ).onEach { fixedCount++ }
            .launchIn(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
    }
}
