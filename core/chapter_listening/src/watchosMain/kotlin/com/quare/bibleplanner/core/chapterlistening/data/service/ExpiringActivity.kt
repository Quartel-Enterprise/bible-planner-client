package com.quare.bibleplanner.core.chapterlistening.data.service

import kotlinx.cinterop.UnsafeNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.performExpiringActivityWithReason
import platform.darwin.DISPATCH_TIME_FOREVER
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import kotlin.concurrent.Volatile

/*
 * Why: the watch has no background task to begin and end as the iPhone does. The system keeps the app running while the
 * block it calls, on a thread of its own, hasn't returned, and calls it again with true when the time is over.
 */
@OptIn(UnsafeNumber::class)
internal class ExpiringActivity(
    name: String,
) {
    private val finished = dispatch_semaphore_create(0)

    // Why: the system sets it from a thread of its own.
    @Volatile
    var hasExpired = false
        private set

    init {
        NSProcessInfo.processInfo.performExpiringActivityWithReason(name) { isExpired ->
            if (isExpired) {
                hasExpired = true
                end()
            } else {
                dispatch_semaphore_wait(finished, DISPATCH_TIME_FOREVER)
            }
        }
    }

    fun end() {
        dispatch_semaphore_signal(finished)
    }
}
