package com.quare.bibleplanner.windows.bridge.reporting

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/*
 * Why: Firebase's SDKs tell GA4 the session of each event, and here nobody else does. One ends after 30 minutes with no
 * event, as theirs do, or a window left open for days would be a single session.
 */
internal class AnalyticsSession(
    private val clock: Clock,
) {
    private val timeout: Duration = 30.minutes
    private var startedAt: Instant? = null
    private var lastEventAt: Instant? = null

    // Why: GA4 only takes digits, and drops the session of any other id without a word.
    fun getId(): Long {
        val now = clock.now()
        val isOver = lastEventAt?.let { last -> now - last > timeout } ?: true
        val start = startedAt?.takeUnless { isOver } ?: now
        startedAt = start
        lastEventAt = now
        return start.epochSeconds
    }
}
