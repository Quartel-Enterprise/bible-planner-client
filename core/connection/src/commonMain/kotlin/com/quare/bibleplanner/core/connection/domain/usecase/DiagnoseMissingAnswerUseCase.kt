package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.NetworkProbeResult
import software.quare.connectivity.IsConnected

internal class DiagnoseMissingAnswerUseCase(
    private val isBehindCaptivePortal: IsBehindCaptivePortal,
    private val isConnected: IsConnected,
    private val hasWrongClock: HasWrongClock,
    private val probeNetwork: ProbeNetwork,
) : DiagnoseMissingAnswer {
    // Why: a network that asks for a sign-in counts as no connection too, so it is asked about first.
    override suspend fun invoke(): ConnectionFailureCause = when {
        isBehindCaptivePortal() -> ConnectionFailureCause.CAPTIVE_PORTAL
        !isConnected() -> ConnectionFailureCause.OFFLINE
        hasWrongClock() -> ConnectionFailureCause.WRONG_CLOCK
        else -> probeNetwork().toCause()
    }

    private fun NetworkProbeResult.toCause(): ConnectionFailureCause = when (this) {
        NetworkProbeResult.GOOD -> ConnectionFailureCause.UNCONFIRMED
        NetworkProbeResult.SLOW -> ConnectionFailureCause.SLOW_NETWORK
        NetworkProbeResult.UNREACHABLE -> ConnectionFailureCause.OFFLINE
    }
}
