package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswer
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/*
 * Why: one function failing on its own is not an outage, so trouble is only told after several requests in a row fail
 * over some time with no answer between them. The screen whose request failed still tells its own failure at once.
 */
internal class ConnectionHealth(
    private val outcomes: ConnectionOutcomes,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val diagnoseMissingAnswer: DiagnoseMissingAnswer,
    applicationScope: ApplicationScope,
) : ObserveConnectionTrouble {
    private val minTroubleDuration: Duration = 10.seconds

    // Why: shared, since finding the cause may ask the network, which once is enough for every screen that wants it.
    private val trouble: Flow<ConnectionTrouble?> = createTroubleFlow().shareIn(
        scope = applicationScope,
        started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
        replay = 1,
    )

    override fun invoke(): Flow<ConnectionTrouble?> = trouble

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun createTroubleFlow(): Flow<ConnectionTrouble?> {
        val cause = combine(
            outcomes.streak.map { streak -> streak.toSuspicion() }.distinctUntilChanged(),
            observeNetwork(),
            ::Pair,
        ).mapLatest { (suspicion, isOnline) -> findCauseOrNull(suspicion, isOnline) }
        return combine(cause, outcomes.streak) { currentCause, streak ->
            currentCause?.let {
                ConnectionTrouble(
                    cause = it,
                    lastAttemptAtMillis = streak.lastAttemptAtMillis,
                )
            }
        }.distinctUntilChanged()
    }

    // Why: what failed without a network says nothing of the server, so it is forgotten once the network is back.
    private fun observeNetwork(): Flow<Boolean> {
        var wasOnline = true
        return networkConnectivityObserver
            .observe()
            .distinctUntilChanged()
            .onEach { isOnline ->
                if (isOnline && !wasOnline) outcomes.forgetFailures()
                wasOnline = isOnline
            }
    }

    private suspend fun findCauseOrNull(
        suspicion: ConnectionSuspicion,
        isOnline: Boolean,
    ): ConnectionFailureCause? = when {
        !isOnline || suspicion == ConnectionSuspicion.NO_ANSWER -> diagnoseMissingAnswer()

        suspicion == ConnectionSuspicion.SERVER -> ConnectionFailureCause.SERVER

        // Why: an overloaded server answers slowly too, so the network is only blamed once it proves slow by itself.
        suspicion == ConnectionSuspicion.SLOW_ANSWERS ->
            diagnoseMissingAnswer().takeIf { it == ConnectionFailureCause.SLOW_NETWORK }

        else -> null
    }

    private fun RequestStreak.toSuspicion(): ConnectionSuspicion = when {
        hasWrongClock -> ConnectionSuspicion.NO_ANSWER
        isLasting() && hasServerTrouble -> ConnectionSuspicion.SERVER
        isLasting() -> ConnectionSuspicion.NO_ANSWER
        slowAnswerCount >= MIN_SLOW_ANSWERS -> ConnectionSuspicion.SLOW_ANSWERS
        else -> ConnectionSuspicion.NONE
    }

    private fun RequestStreak.isLasting(): Boolean {
        val start = firstFailureAtMillis ?: return false
        val end = lastAttemptAtMillis ?: return false
        return failureCount >= MIN_FAILURES && (end - start).milliseconds >= minTroubleDuration
    }

    private companion object {
        const val MIN_FAILURES = 3
        const val MIN_SLOW_ANSWERS = 3
    }
}
