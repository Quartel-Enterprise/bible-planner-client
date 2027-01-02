package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedSession
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: a pull only upserts, so another account signing in without logout wipes local data first;
 * realtime stays foreground-only so a background token refresh never hits Realtime's setAuth,
 * which crashes when the socket died; the reconnect snapshot pull covers what was missed.
 *
 * Everything that talks to the server also waits for the client to hold the session, which the signed-in status it
 * reacts to doesn't promise: in the background the client drops it, and a request goes out as anonymous. The server
 * refuses the pushes, or changes nothing and answers a success that would clear what is pending, and answers the
 * fetches with empty lists.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncCoordinator(
    private val observeAuthenticatedSession: ObserveAuthenticatedSession,
    private val backgroundSession: BackgroundSession,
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
                snapshotPuller.clearLocal()
            }
            previousUserId = session.userId
            coroutineScope {
                val now = currentTimestampProvider.getCurrentTimestamp()
                synchronizers.forEach { it.seed(now) }
                synchronizers.forEach { synchronizer ->
                    launch { pushWhileSessionHeld(synchronizer) }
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

    // Why: a loop started again pushes what is pending at once, with no backoff left from before the session dropped.
    private suspend fun pushWhileSessionHeld(synchronizer: Synchronizer) {
        backgroundSession.observeIsHeld().collectLatest { isHeld ->
            if (isHeld) {
                synchronizer.runPushLoop()
            }
        }
    }

    private suspend fun observeRealtimeWhileForegrounded(synchronizer: Synchronizer) {
        combine(
            appForegroundStateHolder.isForeground,
            backgroundSession.observeIsHeld(),
        ) { isForeground, isHeld -> isForeground && isHeld }
            .distinctUntilChanged()
            .collectLatest { canObserve ->
                if (canObserve) {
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

        /*
         * Why: a pull the session was dropped from starts over once it is back, or nothing would bring that data. Each
         * try observes the session anew: a drop and a reload in a row may reach an observer as no change at all.
         */
        suspend fun pull() {
            mutex.withLock {
                do {
                    backgroundSession.observeIsHeld().first { isHeld -> isHeld }
                    val isSessionKept = backgroundSession
                        .observeIsHeld()
                        .mapLatest { isHeld -> isHeld && isPulledWithSession() }
                        .first()
                } while (!isSessionKept)
            }
        }

        // Why: false when the session was gone once everything was fetched, which is no failure: the pull starts over.
        private suspend fun isPulledWithSession(): Boolean {
            var isSessionKept = true
            val isFetchTrusted = { backgroundSession.isHeld().also { isHeld -> isSessionKept = isHeld } }
            if (!isInitialSyncPending) {
                snapshotPuller.fetchAndApplyAll(isFetchTrusted)
                return isSessionKept
            }
            val start = initialSyncStart ?: TimeSource.Monotonic.markNow().also { initialSyncStart = it }
            initialSyncStatusHolder.update(InitialSyncStatus.BRINGING_DATA)
            val isComplete = snapshotPuller.fetchAndApplyAll(isFetchTrusted)
            if (isComplete) {
                isInitialSyncPending = false
                initialSyncStatusHolder.update(InitialSyncStatus.COMPLETED)
                trackEvent(
                    name = AnalyticsEventNames.INITIAL_SYNC_COMPLETED,
                    params = mapOf(AnalyticsParams.DURATION_MS to start.elapsedNow().inWholeMilliseconds),
                )
            } else if (isSessionKept) {
                initialSyncStatusHolder.update(InitialSyncStatus.FAILED)
            }
            return isSessionKept
        }
    }
}
