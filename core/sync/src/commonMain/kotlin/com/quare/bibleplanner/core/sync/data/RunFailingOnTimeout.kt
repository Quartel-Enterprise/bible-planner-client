package com.quare.bibleplanner.core.sync.data

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/*
 * Why: a timeout is a cancellation. Left as one, a dataset that times out takes the others down with it, and whoever
 * waits for the result never gets one.
 */
internal suspend fun <T> runFailingOnTimeout(block: suspend () -> T): T = try {
    block()
} catch (error: TimeoutCancellationException) {
    currentCoroutineContext().ensureActive()
    throw IllegalStateException("The sync timed out", error)
}
