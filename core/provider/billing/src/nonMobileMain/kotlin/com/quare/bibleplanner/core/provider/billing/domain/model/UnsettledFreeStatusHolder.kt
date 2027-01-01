package com.quare.bibleplanner.core.provider.billing.domain.model

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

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
    var isUnanswered: Boolean = false

    fun onCheckoutOpened() {
        checkoutTimestamp = currentTimestampProvider.getCurrentTimestamp()
    }

    fun onCheckoutEnded() {
        checkoutTimestamp = null
    }

    fun isUnsettled(): Boolean = isUnanswered || checkoutTimestamp?.let { timestamp ->
        currentTimestampProvider.getCurrentTimestamp() - timestamp < checkoutDuration.inWholeMilliseconds
    } == true
}
