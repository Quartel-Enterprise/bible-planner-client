package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class FixWatchesTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var watches: FixWatches
    private lateinit var observeConnectionFixed: FakeObserveConnectionFixed
    private val fixed = mutableListOf<Int>()

    @Test
    fun `GIVEN a watch WHEN each moment worth retrying comes THEN names its number each time`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            watches.start(watch(number = 3))

            // When
            repeat(2) { observeConnectionFixed.flows.single().emit(Unit) }

            // Then
            assertEquals(listOf(3, 3), fixed)
        }

    @Test
    fun `GIVEN a failure with its cause and cost WHEN watching it THEN waits for that cause and cost`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            watches.start(
                watch(
                    number = 1,
                    cause = ConnectionCause.CaptivePortal,
                    isCostly = true,
                ),
            )
            watches.start(
                watch(
                    number = 2,
                    cause = ConnectionCause.SlowNetwork,
                    isCostly = false,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    ConnectionFailureCause.CAPTIVE_PORTAL to true,
                    ConnectionFailureCause.SLOW_NETWORK to false,
                ),
                observeConnectionFixed.requests,
            )
        }

    @Test
    fun `GIVEN two watches WHEN only one is worth retrying THEN only its number is named`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        watches.start(watch(number = 1))
        watches.start(watch(number = 2))

        // When
        observeConnectionFixed.flows[1].emit(Unit)

        // Then
        assertEquals(listOf(2), fixed)
    }

    @Test
    fun `GIVEN a number being watched WHEN watching it again THEN only the new watch is heard`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            watches.start(watch(number = 1))
            watches.start(watch(number = 1))

            // When
            observeConnectionFixed.flows.forEach { flow -> flow.emit(Unit) }

            // Then
            assertEquals(listOf(1), fixed)
        }

    @Test
    fun `GIVEN two watches WHEN stopping one THEN only the other goes on`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        watches.start(watch(number = 1))
        watches.start(watch(number = 2))

        // When
        watches.stop(1)
        observeConnectionFixed.flows.forEach { flow -> flow.emit(Unit) }

        // Then
        assertEquals(listOf(2), fixed)
        assertEquals(listOf(0, 1), observeConnectionFixed.flows.map { flow -> flow.subscriptionCount.value })
    }

    @Test
    fun `GIVEN a watch WHEN stopping a number nobody watches THEN the watch goes on`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        watches.start(watch(number = 1))

        // When
        watches.stop(9)
        observeConnectionFixed.flows.single().emit(Unit)

        // Then
        assertEquals(listOf(1), fixed)
    }

    private fun watch(
        number: Int,
        cause: ConnectionCause = ConnectionCause.Server,
        isCostly: Boolean = false,
    ): ConnectionEvent.Watch = ConnectionEvent.Watch(
        watch = number,
        cause = cause,
        isCostly = isCostly,
    )

    private fun TestScope.prepareScenario() {
        observeConnectionFixed = FakeObserveConnectionFixed()
        watches = FixWatches(
            observeConnectionFixed = observeConnectionFixed,
            scope = backgroundScope,
            onFixed = { watch -> fixed += watch },
        )
    }
}

private class FakeObserveConnectionFixed : ObserveConnectionFixed {
    val requests = mutableListOf<Pair<ConnectionFailureCause, Boolean>>()
    val flows = mutableListOf<MutableSharedFlow<Unit>>()

    override fun invoke(
        cause: ConnectionFailureCause,
        isRetryCostly: Boolean,
    ): Flow<Unit> {
        requests += cause to isRetryCostly
        return MutableSharedFlow<Unit>().also { flow -> flows += flow }
    }
}
