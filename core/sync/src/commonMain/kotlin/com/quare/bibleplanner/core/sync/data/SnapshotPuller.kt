package com.quare.bibleplanner.core.sync.data

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.transaction.DatabaseTransactionRunner
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeSource

/*
 * Why: one instance for the regular sync and SyncOnce, whose pulls take turns, and wiping the previous account's data
 * waits for a pull already writing it: cancelling one doesn't stop the write under way, which would land after the wipe.
 */
internal class SnapshotPuller(
    private val synchronizers: List<Synchronizer>,
    private val runInTransaction: DatabaseTransactionRunner,
    private val trackEvent: TrackEvent,
) {
    private val logger = Logger.withTag(LOG_TAG)
    private val mutex = Mutex()

    /*
     * Why: returns whether every dataset landed, so the first sync after a sign-in knows it is over. A fetch made
     * without the session gets empty lists instead of an error, and applying them would delete the devices and promote
     * the provisional preferences over the server's, so an untrusted fetch is dropped before anything is applied.
     */
    suspend fun fetchAndApplyAll(isFetchTrusted: () -> Boolean = { true }): Boolean = mutex.withLock {
        fetchAndApplyInTurn(isFetchTrusted)
    }

    suspend fun clearLocal() {
        mutex.withLock {
            synchronizers.forEach { it.clearLocal() }
        }
    }

    private suspend fun fetchAndApplyInTurn(isFetchTrusted: () -> Boolean): Boolean {
        val start = TimeSource.Monotonic.markNow()
        val fetchedSnapshots = coroutineScope {
            synchronizers
                .map { synchronizer ->
                    async { suspendRunCatching { runFailingOnTimeout(synchronizer::fetchSnapshot) } }
                }.awaitAll()
        }
        val fetchDuration = start.elapsedNow()
        if (!isFetchTrusted()) {
            logger.w { "Dropped ${synchronizers.size} snapshots fetched without the session" }
            trackEvent(
                name = AnalyticsEventNames.SYNC_FAILED,
                params = emptyMap(),
            )
            return false
        }
        var hasFailure = false
        fetchedSnapshots.forEach { fetchedSnapshot ->
            suspendRunCatching { runFailingOnTimeout { applyAtOnce(fetchedSnapshot.getOrThrow()) } }
                .onFailure { error ->
                    hasFailure = true
                    logger.e(error) { "Failed to pull snapshot" }
                }
        }
        logger.d { "Pulled ${synchronizers.size} snapshots: fetched in $fetchDuration, done in ${start.elapsedNow()}" }
        trackEvent(
            name = if (hasFailure) AnalyticsEventNames.SYNC_FAILED else AnalyticsEventNames.SYNC_COMPLETED,
            params = emptyMap(),
        )
        return !hasFailure
    }

    /*
     * Why: every row written alone makes each screen that observes the database read it all again, which on a watch
     * takes seconds per row and leaves the reading of the day wrong for minutes after a sign-in. One transaction per
     * dataset tells them once, and a dataset that fails leaves nothing half applied without holding the others back.
     */
    private suspend fun applyAtOnce(snapshot: FetchedSnapshot) {
        runInTransaction(snapshot::apply)
    }

    private companion object {
        const val LOG_TAG = "Sync"
    }
}
