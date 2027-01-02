package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ConnectionHealthTest {
    private var now = 0L
    private val isOnline = MutableStateFlow(true)
    private lateinit var health: ConnectionHealth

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
            health.recordNoAnswer()
        }

        // Then
        assertEquals(ConnectionFailureCause.UNCONFIRMED, health().first()?.cause)
    }

    @Test
    fun `GIVEN requests without an answer WHEN one of them is a server error THEN the server is the cause`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        health.recordNoAnswer()
        now = 30_000L
        health.recordServerTrouble()
        now = 60_000L
        health.recordNoAnswer()

        // Then
        assertEquals(ConnectionFailureCause.SERVER, health().first()?.cause)
    }

    @Test
    fun `GIVEN a server in trouble WHEN it answers again THEN the trouble is over`() = runTest {
        // Given
        prepareScenario(isConnected = true)
        failWithServerTrouble(atMillis = listOf(0L, 5_000L, 10_000L))

        // When
        health.recordAnswer()

        // Then
        assertNull(health().first())
    }

    @Test
    fun `GIVEN failures WHEN an answer comes between them THEN the count starts again`() = runTest {
        // Given
        prepareScenario(isConnected = true)

        // When
        failWithServerTrouble(atMillis = listOf(0L, 20_000L))
        health.recordAnswer()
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

    private fun failWithServerTrouble(atMillis: List<Long>) {
        atMillis.forEach { time ->
            now = time
            health.recordServerTrouble()
        }
    }

    private fun prepareScenario(isConnected: Boolean) {
        isOnline.value = isConnected
        health = ConnectionHealth(
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            currentTimestampProvider = CurrentTimestampProvider { now },
        )
    }
}
