package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: the network and the other requests tell most recoveries at once. A page standing still makes no request though,
 * and a Wi-Fi without internet looks connected, so it also asks the server now and then, less and less often.
 */
internal class ObserveConnectionFixedUseCase(
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val observeConnectionTrouble: ObserveConnectionTrouble,
    private val checkConnection: CheckConnection,
    private val timeSource: TimeSource,
) : ObserveConnectionFixed {
    private val firstCheckDelay: Duration = 10.seconds
    private val maxCheckDelay: Duration = 60.seconds

    // Why: a retry that fails again puts a new failure on screen, which goes on waiting longer instead of starting over.
    private val retryMemory: Duration = 2.minutes
    private val lastRetries = MutableStateFlow<Map<RetryKey, Retry>>(emptyMap())

    override fun invoke(
        cause: ConnectionFailureCause,
        isRetryCostly: Boolean,
    ): Flow<Unit> = flow {
        val key = RetryKey(
            cause = cause,
            isCostly = isRetryCostly,
        )
        while (true) {
            val checkDelay = getNextDelay(key)
            merge(
                observeRecovery(cause),
                observeChecks(
                    firstDelay = checkDelay,
                    isRetryCostly = isRetryCostly,
                ),
            ).first()
            val retry = Retry(
                nextDelay = calculateNextDelay(checkDelay),
                mark = timeSource.markNow(),
            )
            lastRetries.update { retries -> retries + (key to retry) }
            emit(Unit)
        }
    }

    private fun getNextDelay(key: RetryKey): Duration = lastRetries.value[key]
        ?.takeIf { retry -> retry.mark.elapsedNow() < retryMemory }
        ?.nextDelay ?: firstCheckDelay

    private fun observeRecovery(cause: ConnectionFailureCause): Flow<Unit> = observeIsWorking(cause)
        .dropWhile { isWorking -> isWorking }
        .filter { isWorking -> isWorking }
        .map { }

    private fun observeIsWorking(cause: ConnectionFailureCause): Flow<Boolean> =
        if (cause == ConnectionFailureCause.OFFLINE || cause == ConnectionFailureCause.CAPTIVE_PORTAL) {
            networkConnectivityObserver.observe()
        } else {
            observeConnectionTrouble().map { trouble -> trouble == null }
        }

    private fun observeChecks(
        firstDelay: Duration,
        isRetryCostly: Boolean,
    ): Flow<Unit> = flow {
        var checkDelay = firstDelay
        var hasSeenFailure = false
        while (true) {
            delay(checkDelay)
            val isWorking = checkConnection().isSuccess
            // Why: with the server answering all along, only that request failed, and no check will say it is fixed.
            if (isWorking && isRetryCostly && !hasSeenFailure) return@flow
            if (isWorking) emit(Unit)
            hasSeenFailure = hasSeenFailure || !isWorking
            checkDelay = calculateNextDelay(checkDelay)
        }
    }

    private fun calculateNextDelay(current: Duration): Duration = (current * 2).coerceAtMost(maxCheckDelay)

    private data class RetryKey(
        val cause: ConnectionFailureCause,
        val isCostly: Boolean,
    )

    private class Retry(
        val nextDelay: Duration,
        val mark: TimeMark,
    )
}
