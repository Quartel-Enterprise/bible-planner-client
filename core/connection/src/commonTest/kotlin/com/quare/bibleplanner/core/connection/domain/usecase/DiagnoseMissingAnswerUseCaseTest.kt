package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.NetworkProbeResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DiagnoseMissingAnswerUseCaseTest {
    private lateinit var diagnose: DiagnoseMissingAnswerUseCase

    @Test
    fun `GIVEN a network that asks for a sign-in WHEN diagnosing THEN says so over the missing connection`() = runTest {
        // Given
        prepareScenario(
            isBehindPortal = true,
            isOnline = false,
        )

        // When
        val cause = diagnose()

        // Then
        assertEquals(ConnectionFailureCause.CAPTIVE_PORTAL, cause)
    }

    @Test
    fun `GIVEN no network WHEN diagnosing THEN the device is offline`() = runTest {
        // Given
        prepareScenario(isOnline = false)

        // When
        val cause = diagnose()

        // Then
        assertEquals(ConnectionFailureCause.OFFLINE, cause)
    }

    @Test
    fun `GIVEN a clock the server certificate refuses WHEN diagnosing THEN the clock is the cause`() = runTest {
        // Given
        prepareScenario(isClockWrong = true)

        // When
        val cause = diagnose()

        // Then
        assertEquals(ConnectionFailureCause.WRONG_CLOCK, cause)
    }

    @Test
    fun `GIVEN a network WHEN diagnosing THEN what the site answers decides the side`() = runTest {
        // Given
        val expected = mapOf(
            NetworkProbeResult.GOOD to ConnectionFailureCause.UNCONFIRMED,
            NetworkProbeResult.SLOW to ConnectionFailureCause.SLOW_NETWORK,
            NetworkProbeResult.UNREACHABLE to ConnectionFailureCause.OFFLINE,
        )

        expected.forEach { (probeResult, expectedCause) ->
            prepareScenario(probeResult = probeResult)

            // When
            val cause = diagnose()

            // Then
            assertEquals(expectedCause, cause)
        }
    }

    private fun prepareScenario(
        isBehindPortal: Boolean = false,
        isOnline: Boolean = true,
        isClockWrong: Boolean = false,
        probeResult: NetworkProbeResult = NetworkProbeResult.GOOD,
    ) {
        diagnose = DiagnoseMissingAnswerUseCase(
            isBehindCaptivePortal = { isBehindPortal },
            isConnected = { isOnline },
            hasWrongClock = { isClockWrong },
            probeNetwork = { probeResult },
        )
    }
}
