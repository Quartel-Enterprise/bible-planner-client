package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.connection.domain.usecase.HasWrongClock
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ConnectionOutcomes(
    private val currentTimestampProvider: CurrentTimestampProvider,
) : ConnectionOutcomeRecorder,
    HasWrongClock {
    private val slowAnswer: Duration = 8.seconds
    private val emptyStreak = RequestStreak(
        failureCount = 0,
        slowAnswerCount = 0,
        hasServerTrouble = false,
        hasWrongClock = false,
        firstFailureAtMillis = null,
        lastAttemptAtMillis = null,
    )

    val streak: StateFlow<RequestStreak>
        field = MutableStateFlow<RequestStreak>(emptyStreak)

    override fun invoke(): Boolean = streak.value.hasWrongClock

    override fun recordAnswer(duration: Duration) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        streak.update { current ->
            emptyStreak.copy(
                slowAnswerCount = if (duration >= slowAnswer) current.slowAnswerCount + 1 else 0,
                lastAttemptAtMillis = now,
            )
        }
    }

    override fun recordReached() {
        if (streak.value.hasWrongClock) streak.value = emptyStreak
    }

    override fun recordServerTrouble() {
        recordFailure {
            it.copy(
                hasServerTrouble = true,
                hasWrongClock = false,
            )
        }
    }

    override fun recordNoAnswer() {
        recordFailure { it }
    }

    override fun recordWrongClock() {
        recordFailure { it.copy(hasWrongClock = true) }
    }

    fun forgetFailures() {
        streak.value = emptyStreak.copy(lastAttemptAtMillis = streak.value.lastAttemptAtMillis)
    }

    private fun recordFailure(mark: (RequestStreak) -> RequestStreak) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        streak.update { current ->
            mark(current).copy(
                failureCount = current.failureCount + 1,
                firstFailureAtMillis = current.firstFailureAtMillis ?: now,
                lastAttemptAtMillis = now,
            )
        }
    }
}
