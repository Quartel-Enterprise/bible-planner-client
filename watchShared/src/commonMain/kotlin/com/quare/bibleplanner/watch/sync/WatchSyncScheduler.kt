package com.quare.bibleplanner.watch.sync

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/*
 * Why: watchOS has no job that waits for the network, as WorkManager does on Wear OS. While the app runs this waits for
 * it, and for the time it doesn't, Swift asks the system for a background refresh, which calls syncInBackground.
 */
internal class WatchSyncScheduler(
    private val refreshWatchData: RefreshWatchData,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    coroutineScope: CoroutineScope,
) : ScheduleWatchSync {
    private val firstRetryDelay = 30.seconds
    private val longestRetryDelay = 15.minutes

    // Why: the system gives a background refresh a few seconds, and suspends the app if it takes longer.
    private val backgroundTimeLimit = 15.seconds

    private val lastRequest = MutableStateFlow(NO_REQUEST)
    private val lastEndedRequest = MutableStateFlow(NO_REQUEST)
    val isPending: Boolean get() = lastRequest.value != lastEndedRequest.value

    /*
     * Why: a new request replaces the sync under way, so marks made one after the other leave in a single one and don't
     * wait for the retry of one that failed. What the server didn't confirm stays pending for the next.
     */
    init {
        coroutineScope.launch {
            lastRequest.filter { request -> request != NO_REQUEST }.collectLatest { request ->
                syncUntilItEnds()
                lastEndedRequest.value = request
            }
        }
    }

    override fun invoke() {
        request()
    }

    // Why: false asks for another background refresh later.
    suspend fun syncInBackground(): Boolean {
        val request = request()
        return withTimeoutOrNull(backgroundTimeLimit) {
            lastEndedRequest.first { endedRequest -> endedRequest >= request }
        } != null
    }

    private fun request(): Int = lastRequest.updateAndGet { request -> request + 1 }

    private suspend fun syncUntilItEnds() {
        var retryDelay = firstRetryDelay
        while (true) {
            networkConnectivityObserver.observe().first { isOnline -> isOnline }
            if (sync() != SyncOnceResult.FAILED) return
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(longestRetryDelay)
        }
    }

    private suspend fun sync(): SyncOnceResult = suspendRunCatching { refreshWatchData() }
        .onFailure { throwable -> Logger.e(throwable) { "Failed to sync the watch" } }
        .getOrDefault(SyncOnceResult.FAILED)

    private companion object {
        const val NO_REQUEST = 0
    }
}
