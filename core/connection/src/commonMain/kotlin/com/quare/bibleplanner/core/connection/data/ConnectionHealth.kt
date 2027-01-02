package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/*
 * Why: one function failing on its own is not an outage, so trouble is only told after several requests in a row fail
 * over some time with no answer between them. The screen whose request failed still tells its own failure at once.
 */
internal class ConnectionHealth(
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : ConnectionOutcomeRecorder,
    ObserveConnectionTrouble {
    private val minTroubleDuration: Duration = 10.seconds

    private val streak = MutableStateFlow(
        RequestStreak(
            failureCount = 0,
            hasServerTrouble = false,
            firstFailureAtMillis = null,
            lastAttemptAtMillis = null,
        ),
    )

    override fun recordAnswer() {
        val now = currentTimestampProvider.getCurrentTimestamp()
        streak.value = RequestStreak(
            failureCount = 0,
            hasServerTrouble = false,
            firstFailureAtMillis = null,
            lastAttemptAtMillis = now,
        )
    }

    override fun recordServerTrouble() {
        recordFailure(isServerTrouble = true)
    }

    override fun recordNoAnswer() {
        recordFailure(isServerTrouble = false)
    }

    override fun invoke(): Flow<ConnectionTrouble?> = combine(
        streak,
        networkConnectivityObserver.observe(),
    ) { current, isOnline ->
        val cause = if (isOnline) current.findCauseOrNull() else ConnectionFailureCause.OFFLINE
        cause?.let {
            ConnectionTrouble(
                cause = it,
                lastAttemptAtMillis = current.lastAttemptAtMillis,
            )
        }
    }.distinctUntilChanged()

    private fun recordFailure(isServerTrouble: Boolean) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        streak.update { current ->
            RequestStreak(
                failureCount = current.failureCount + 1,
                hasServerTrouble = current.hasServerTrouble || isServerTrouble,
                firstFailureAtMillis = current.firstFailureAtMillis ?: now,
                lastAttemptAtMillis = now,
            )
        }
    }

    private fun RequestStreak.findCauseOrNull(): ConnectionFailureCause? {
        val start = firstFailureAtMillis ?: return null
        val end = lastAttemptAtMillis ?: return null
        val isLasting = failureCount >= MIN_FAILURES && (end - start).milliseconds >= minTroubleDuration
        return when {
            !isLasting -> null
            hasServerTrouble -> ConnectionFailureCause.SERVER
            else -> ConnectionFailureCause.UNCONFIRMED
        }
    }

    private companion object {
        const val MIN_FAILURES = 3
    }
}
