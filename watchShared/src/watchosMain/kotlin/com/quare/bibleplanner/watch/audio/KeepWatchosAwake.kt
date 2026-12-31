package com.quare.bibleplanner.watch.audio

import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import kotlinx.cinterop.UnsafeNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.performExpiringActivityWithReason
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.darwin.dispatch_time
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the system keeps the app running while the block it calls, on a thread of its own, hasn't returned, and calls it
 * again with true when the time is over.
 */
internal class KeepWatchosAwake : KeepWatchAwake {
    private val awakeTime = 30.seconds

    @OptIn(UnsafeNumber::class)
    override fun invoke() {
        val expiration = dispatch_semaphore_create(0)
        NSProcessInfo.processInfo.performExpiringActivityWithReason("next episode") { isExpired ->
            if (isExpired) {
                dispatch_semaphore_signal(expiration)
            } else {
                dispatch_semaphore_wait(
                    dsema = expiration,
                    timeout = dispatch_time(
                        `when` = DISPATCH_TIME_NOW,
                        delta = awakeTime.inWholeNanoseconds,
                    ),
                )
            }
        }
    }
}
