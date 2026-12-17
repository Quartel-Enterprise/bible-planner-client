package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedSession
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: a pull only upserts, so another account signing in without logout wipes local data first;
 * realtime stays foreground-only so a background token refresh never hits Realtime's setAuth,
 * which crashes when the socket died; the reconnect snapshot pull covers what was missed.
 */
internal class SyncCoordinator(
    private val observeAuthenticatedSession: ObserveAuthenticatedSession,
    private val synchronizers: List<Synchronizer>,
    private val snapshotPuller: SnapshotPuller,
    private val realtime: Realtime,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val initialSyncStatusHolder: InitialSyncStatusHolder,
    private val trackEvent: TrackEvent,
) : ObserveSync {
    override suspend fun invoke() {
        var previousUserId: String? = null
        observeAuthenticatedSession().collectLatest { session ->
            initialSyncStatusHolder.update(InitialSyncStatus.IDLE)
            if (session == null) {
                previousUserId = null
                return@collectLatest
            }
            if (previousUserId != null && previousUserId != session.userId) {
                synchronizers.forEach { it.clearLocal() }
            }
            previousUserId = session.userId
            coroutineScope {
                val now = currentTimestampProvider.getCurrentTimestamp()
                synchronizers.forEach { it.seed(now) }
                synchronizers.forEach { synchronizer ->
                    launch { synchronizer.runPushLoop() }
                    launch { observeRealtimeWhileForegrounded(synchronizer) }
                }
                val sessionPuller = SessionPuller(isInitialSyncPending = session.isSignIn)
                // Why: realtime takes a while to connect, and the device has none of the account's data meanwhile.
                if (session.isSignIn) {
                    launch { sessionPuller.pull() }
                }
                launch { pullOnConnected(sessionPuller) }
            }
        }
    }

    private suspend fun observeRealtimeWhileForegrounded(synchronizer: Synchronizer) {
        appForegroundStateHolder.isForeground.collectLatest { isForeground ->
            if (isForeground) {
                synchronizer.observeRealtime()
            }
        }
    }

    private suspend fun pullOnConnected(sessionPuller: SessionPuller) {
        realtime.status
            .filter { it == Realtime.Status.CONNECTED }
            .collect { sessionPuller.pull() }
    }

    /*
     * Why: one per signed-in session. The pulls take turns, so the one realtime's connection starts still covers
     * what changed while the first was fetching, and a failed first sync completes on the next pull.
     */
    private inner class SessionPuller(
        private var isInitialSyncPending: Boolean,
    ) {
        private val mutex = Mutex()
        private var initialSyncStart: TimeMark? = null

        suspend fun pull() {
            mutex.withLock {
                if (!isInitialSyncPending) {
                    snapshotPuller.fetchAndApplyAll()
                    return
                }
                val start = initialSyncStart ?: TimeSource.Monotonic.markNow().also { initialSyncStart = it }
                initialSyncStatusHolder.update(InitialSyncStatus.BRINGING_DATA)
                val isComplete = snapshotPuller.fetchAndApplyAll()
                if (isComplete) {
                    isInitialSyncPending = false
                    initialSyncStatusHolder.update(InitialSyncStatus.COMPLETED)
                    trackEvent(
                        name = AnalyticsEventNames.INITIAL_SYNC_COMPLETED,
                        params = mapOf(AnalyticsParams.DURATION_MS to start.elapsedNow().inWholeMilliseconds),
                    )
                } else {
                    initialSyncStatusHolder.update(InitialSyncStatus.FAILED)
                }
            }
        }
    }
}
