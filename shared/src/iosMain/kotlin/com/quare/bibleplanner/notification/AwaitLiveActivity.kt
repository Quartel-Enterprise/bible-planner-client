package com.quare.bibleplanner.notification

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

private val shownTimeout = 2.seconds

/*
 * Why: iOS may suspend the app once the download ends, so its last change is waited for; bounded, since the background
 * time may be about to end and the update must not hold it forever.
 */
internal suspend fun awaitLiveActivity(update: (onShown: () -> Unit) -> Unit) {
    withTimeoutOrNull(shownTimeout) {
        suspendCancellableCoroutine { continuation ->
            update { continuation.resume(Unit) }
        }
    }
}
