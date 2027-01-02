package com.quare.bibleplanner.core.provider.billing.domain.model

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/*
 * Why: a Free status may not be the last word. RevenueCat may have never answered, or a checkout may be open in the browser,
 * where the person can still pay after they leave the paywall, whose own wait ends with it.
 */
internal class UnsettledFreeStatusHolder(
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    private val checkoutDuration: Duration = 1.hours

    // Why: volatile, since the paywall, the requests and the checks run on different threads.
    @Volatile
    private var checkoutTimestamp: Long? = null

    // Why: offline, Free only stands for an answer that never came.
    @Volatile
    private var failedReads: Int = 0

    // Why: the paywall's own wait asks every few seconds, so nobody else has to meanwhile.
    @Volatile
    var lastAskedTimestamp: Long = 0L
        private set

    val isUnanswered: Boolean
        get() = failedReads > 0

    // Why: a request RevenueCat keeps refusing would otherwise be sent, and reported, every minute for as long as the app is open.
    val retryInterval: Duration
        get() = if (isCheckoutOpen()) 1.minutes else minOf((1 shl minOf(failedReads - 1, 4)).minutes, 15.minutes)

    fun onAsked() {
        lastAskedTimestamp = currentTimestampProvider.getCurrentTimestamp()
    }

    fun onUnanswered() {
        failedReads++
    }

    fun onAnswered() {
        failedReads = 0
    }

    fun onCheckoutOpened() {
        checkoutTimestamp = currentTimestampProvider.getCurrentTimestamp()
    }

    fun onCheckoutEnded() {
        checkoutTimestamp = null
    }

    fun isUnsettled(): Boolean = isUnanswered || isCheckoutOpen()

    private fun isCheckoutOpen(): Boolean = checkoutTimestamp?.let { timestamp ->
        currentTimestampProvider.getCurrentTimestamp() - timestamp < checkoutDuration.inWholeMilliseconds
    } == true
}
