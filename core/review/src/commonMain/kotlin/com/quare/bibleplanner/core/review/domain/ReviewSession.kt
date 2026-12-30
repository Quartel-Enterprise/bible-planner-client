package com.quare.bibleplanner.core.review.domain

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/*
 * Why: someone just asked for money, for a login or for an update, or who just saw an error, is in no
 * mood to rate the app, so nothing else is asked until they come back another time.
 */
class ReviewSession(
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    // Why: the process outlives the visit on Android, so a visit ends after a while away, as in the analytics.
    private val timeAwayToEndSession: Duration = 30.minutes
    private val state = MutableStateFlow(
        ReviewSessionState(
            startedAt = currentTimestampProvider.getCurrentTimestamp(),
            leftAt = null,
            isInterrupted = false,
        ),
    )

    val startedAt: Long
        get() = state.value.startedAt

    val isInterrupted: Boolean
        get() = state.value.isInterrupted

    fun onInterrupted() {
        state.update { it.copy(isInterrupted = true) }
    }

    // Why: a new follower of the foreground reports the background again, and the absence began at the first report.
    fun onBackgrounded() {
        state.update { it.copy(leftAt = it.leftAt ?: currentTimestampProvider.getCurrentTimestamp()) }
    }

    fun onForegrounded() {
        val now = currentTimestampProvider.getCurrentTimestamp()
        state.update { current ->
            val hasEnded = current.leftAt?.let { (now - it).milliseconds >= timeAwayToEndSession } ?: false
            if (hasEnded) {
                ReviewSessionState(
                    startedAt = now,
                    leftAt = null,
                    isInterrupted = false,
                )
            } else {
                current.copy(leftAt = null)
            }
        }
    }
}
