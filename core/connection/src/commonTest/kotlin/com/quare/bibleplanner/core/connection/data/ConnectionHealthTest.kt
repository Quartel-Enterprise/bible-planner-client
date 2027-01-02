package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class ConnectionHealthTest {
    private var now = 0L
    private val isOnline = MutableStateFlow(true)
    private lateinit var outcomes: ConnectionOutcomes
    private lateinit var health: ConnectionHealth
    private var diagnosisCount = 0

    @Test
    fun `GIVEN a network WHEN the server keeps failing for a while THEN the server is the cause`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        failWithServerTrouble(atMillis = listOf(0L, 5_000L, 10_000L))

        // Then
        val trouble = health().first()
        assertEquals(ConnectionFailureCause.SERVER, trouble?.cause)
        assertEquals(10_000L, trouble?.lastAttemptAtMillis)
    }

    @Test
    fun `GIVEN a network WHEN a burst of requests fails at once THEN there is no trouble yet`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        failWithServerTrouble(atMillis = listOf(0L, 100L, 200L, 300L))

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN a network WHEN only two requests fail THEN there is no trouble yet`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        failWithServerTrouble(atMillis = listOf(0L, 60_000L))

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN a network WHEN nobody answers for a while THEN no side is blamed`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        listOf(0L, 30_000L, 60_000L).forEach { time ->
            now = time
            outcomes.recordNoAnswer()
        }

        // Then
        assertEquals(ConnectionFailureCause.UNCONFIRMED, health().first()?.cause)
    }

    @Test
    fun `GIVEN requests without an answer WHEN one of them is a server error THEN the server is the cause`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        outcomes.recordNoAnswer()
        now = 30_000L
        outcomes.recordServerTrouble()
        now = 60_000L
        outcomes.recordNoAnswer()

        // Then
        assertEquals(ConnectionFailureCause.SERVER, health().first()?.cause)
    }

    @Test
    fun `GIVEN a server in trouble WHEN it answers again THEN the trouble is over`() = runTest {
        // Given
        prepareScenario(isConnected = true)
        failWithServerTrouble(atMillis = listOf(0L, 5_000L, 10_000L))

        // When
        outcomes.recordAnswer(1.seconds)

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN failures WHEN an answer comes between them THEN the count starts again`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        failWithServerTrouble(atMillis = listOf(0L, 20_000L))
        outcomes.recordAnswer(1.seconds)
        failWithServerTrouble(atMillis = listOf(40_000L, 60_000L))

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN a server in trouble WHEN the device loses its network THEN the internet is the cause`() = runTest {
        // Given
        prepareScenario(isConnected = true)
        failWithServerTrouble(atMillis = listOf(0L, 5_000L, 10_000L))

        // When
        isOnline.value = false

        // Then
        assertEquals(ConnectionFailureCause.OFFLINE, health().first()?.cause)
    }

    @Test
    fun `GIVEN no network WHEN nothing was requested THEN the internet is the cause`() = runTest {
        // Given
        prepareScenario(isConnected = false)

        // When
        val trouble = health().first()

        // Then
        assertEquals(ConnectionFailureCause.OFFLINE, trouble?.cause)
        assertNull(trouble?.lastAttemptAtMillis)
    }

    @Test
    fun `GIVEN a slow network WHEN the answers keep coming late THEN the network is the cause`() = runTest {
        // Given
        prepareScenario(
            isConnected = true,
            diagnosis = ConnectionFailureCause.SLOW_NETWORK,
        )

        // When
        repeat(3) { outcomes.recordAnswer(9.seconds) }

        // Then
        assertEquals(ConnectionFailureCause.SLOW_NETWORK, health().first()?.cause)
    }

    @Test
    fun `GIVEN a good network WHEN our server answers late THEN the network is not blamed`() = runTest {
        // Given
        prepareScenario(
            isConnected = true,
            diagnosis = ConnectionFailureCause.UNCONFIRMED,
        )

        // When
        repeat(3) { outcomes.recordAnswer(9.seconds) }

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN late answers WHEN a quick one comes THEN the count starts again`() = runTest {
        // Given
        prepareScenario(
            isConnected = true,
            diagnosis = ConnectionFailureCause.SLOW_NETWORK,
        )

        // When
        repeat(2) { outcomes.recordAnswer(9.seconds) }
        outcomes.recordAnswer(1.seconds)
        outcomes.recordAnswer(9.seconds)

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN a wrong clock WHEN the first request is refused THEN it is told at once`() = runTest {
        // Given
        prepareScenario(
            isConnected = true,
            diagnosis = ConnectionFailureCause.WRONG_CLOCK,
        )

        // When
        outcomes.recordWrongClock()

        // Then
        assertEquals(ConnectionFailureCause.WRONG_CLOCK, health().first()?.cause)
    }

    private fun failWithServerTrouble(atMillis: List<Long>) {
        atMillis.forEach { time ->
            now = time
            outcomes.recordServerTrouble()
        }
    }

    @Test
    fun `GIVEN a wrong clock set right WHEN any answer comes THEN the clock is no longer wrong`() = runTest {
        // Given
        prepareScenario(isConnected = true)
        outcomes.recordWrongClock()
        val wasWrong = outcomes()

        // When
        outcomes.recordReached()

        // Then
        assertTrue(wasWrong)
        assertFalse(outcomes())
    }

    @Test
    fun `GIVEN requests that failed without a network WHEN it comes back THEN there is no trouble`() = runTest {
        // Given
        prepareScenario(isConnected = false)
        val troubles = mutableListOf<ConnectionTrouble?>()
        backgroundScope.launch { health().collect { trouble -> troubles += trouble } }
        runCurrent()
        listOf(0L, 6_000L, 12_000L).forEach { time ->
            now = time
            outcomes.recordNoAnswer()
        }
        runCurrent()

        // When
        isOnline.value = true
        runCurrent()

        // Then
        assertNull(troubles.last())
    }

    @Test
    fun `GIVEN several screens watching WHEN the network drops THEN the cause is found once for all`() = runTest {
        // Given
        prepareScenario(isConnected = true)
        repeat(3) { health().launchIn(backgroundScope) }
        runCurrent()

        // When
        isOnline.value = false
        runCurrent()

        // Then
        assertEquals(1, diagnosisCount)
    }

    private fun TestScope.prepareScenario(
        isConnected: Boolean,
        diagnosis: ConnectionFailureCause = ConnectionFailureCause.UNCONFIRMED,
    ) {
        isOnline.value = isConnected
        outcomes = ConnectionOutcomes(currentTimestampProvider = CurrentTimestampProvider { now })
        health = ConnectionHealth(
            outcomes = outcomes,
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            diagnoseMissingAnswer = {
                diagnosisCount++
                if (isOnline.value) diagnosis else ConnectionFailureCause.OFFLINE
            },
            applicationScope = ApplicationScope(backgroundScope),
        )
    }
}
