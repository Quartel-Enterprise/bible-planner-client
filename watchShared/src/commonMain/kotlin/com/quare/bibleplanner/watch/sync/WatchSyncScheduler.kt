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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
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

    // Why: the system ends a background refresh at 15 seconds, and starting the app takes some of them.
    private val backgroundTimeLimit = 10.seconds

    private val lastRequest = MutableStateFlow(NO_REQUEST)
    private val lastEndedRequest = MutableStateFlow(NO_REQUEST)
    private val lastFailedRequest = MutableStateFlow(NO_REQUEST)
    val isPending: Boolean get() = lastRequest.value != lastEndedRequest.value

    // Why: a sync also ends with nobody signed in, when there is no reading to bring.
    var hasSyncedAccount: Boolean = false
        private set

    // Why: a process that hasn't synced yet has nothing pending, and may still have marks an earlier one didn't send.
    val hasSentEverything: Boolean get() = lastEndedRequest.value != NO_REQUEST && !isPending

    /*
     * Why: a new request replaces the sync under way, so marks made one after the other leave in a single one and don't
     * wait for the retry of one that failed. What the server didn't confirm stays pending for the next.
     */
    init {
        coroutineScope.launch {
            lastRequest.filter { request -> request != NO_REQUEST }.collectLatest { request ->
                syncUntilItEnds(request)
                lastEndedRequest.value = request
            }
        }
    }

    override fun invoke() {
        request()
    }

    // Why: for a sync that only refreshes, which a pending one already does.
    fun requestUnlessPending() {
        if (!isPending) request()
    }

    // Why: gives up at the first failure, since the app is suspended long before the next try.
    suspend fun syncInBackground(): Boolean {
        val request = request()
        return withTimeoutOrNull(backgroundTimeLimit) {
            combine(
                lastEndedRequest,
                lastFailedRequest,
            ) { endedRequest, failedRequest ->
                when {
                    endedRequest >= request -> true
                    failedRequest >= request -> false
                    else -> null
                }
            }.filterNotNull().first()
        } ?: false
    }

    private fun request(): Int = lastRequest.updateAndGet { request -> request + 1 }

    private suspend fun syncUntilItEnds(request: Int) {
        var retryDelay = firstRetryDelay
        while (true) {
            networkConnectivityObserver.observe().first { isOnline -> isOnline }
            val result = sync()
            hasSyncedAccount = result == SyncOnceResult.COMPLETED
            if (result != SyncOnceResult.FAILED) return
            lastFailedRequest.value = request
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
