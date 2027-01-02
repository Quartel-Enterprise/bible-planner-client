package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveConnectionFixedUseCaseTest {
    private val isOnline = MutableStateFlow(true)
    private val trouble = MutableStateFlow<ConnectionTrouble?>(null)
    private var fixedCount = 0

    @Test
    fun `GIVEN a server failure WHEN the trouble ends THEN tells it is fixed once`() = runTest {
        // GIVEN
        prepareScenario(ConnectionFailureCause.SERVER)

        // WHEN
        trouble.value = ConnectionTrouble(
            cause = ConnectionFailureCause.SERVER,
            lastAttemptAtMillis = null,
        )
        trouble.value = null

        // THEN
        assertEquals(1, fixedCount)
    }

    @Test
    fun `GIVEN a failure with no trouble seen WHEN nothing changes THEN tells nothing`() = runTest {
        // GIVEN and WHEN
        prepareScenario(ConnectionFailureCause.SERVER)

        // THEN
        assertEquals(0, fixedCount)
    }

    @Test
    fun `GIVEN an offline failure WHEN the network comes back THEN tells it is fixed`() = runTest {
        // GIVEN
        isOnline.value = false
        prepareScenario(ConnectionFailureCause.OFFLINE)

        // WHEN
        isOnline.value = true

        // THEN
        assertEquals(1, fixedCount)
    }

    private fun TestScope.prepareScenario(cause: ConnectionFailureCause) {
        val observeConnectionFixed = ObserveConnectionFixedUseCase(
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            observeConnectionTrouble = { trouble },
        )
        observeConnectionFixed(cause)
            .onEach { fixedCount++ }
            .launchIn(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
    }
}
