package com.quare.bibleplanner.core.provider.measurementprotocol

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/*
 * Why: a watch is often out of reach of any network, and what happened then, such as a failure to connect it, is what
 * its reports are for. The events wait in order, in memory: they are lost only if the system ends the app meanwhile.
 */
internal class RetryingSendAnalyticsEvent(
    private val sendEvent: SendAnalyticsEvent,
    private val clock: Clock,
    private val isOnline: Flow<Boolean>,
) : SendAnalyticsEvent {
    private val firstWait: Duration = 5.seconds

    // Why: a watch app is open for seconds, so a longer wait would miss the moments it could send.
    private val longestWait: Duration = 1.minutes

    // Why: GA4 drops an event older than this.
    private val maxAge: Duration = 72.hours

    override suspend fun invoke(event: AnalyticsEvent): SendAnalyticsEventResult {
        var wait = firstWait
        while (clock.now() - event.happenedAt <= maxAge) {
            val result = sendEvent(event)
            if (result != SendAnalyticsEventResult.Unreachable) return result
            val hasNetworkReturned = withTimeoutOrNull(wait) { awaitNetworkReturn() } != null
            wait = if (hasNetworkReturned) firstWait else minOf(wait * 2, longestWait)
        }
        return SendAnalyticsEventResult.Failed
    }

    // Why: only a network that comes back ends the wait, since the event failed with the one the watch says it has.
    private suspend fun awaitNetworkReturn() {
        isOnline.dropWhile { isOnlineNow -> isOnlineNow }.first { isOnlineNow -> isOnlineNow }
    }
}
