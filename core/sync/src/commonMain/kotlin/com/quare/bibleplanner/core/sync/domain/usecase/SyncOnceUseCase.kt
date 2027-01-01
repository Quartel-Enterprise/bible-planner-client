package com.quare.bibleplanner.core.sync.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.sync.data.SnapshotPuller
import com.quare.bibleplanner.core.sync.data.runFailingOnTimeout
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedSession
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncOnceUseCase(
    private val observeAuthenticatedSession: ObserveAuthenticatedSession,
    private val isSignedOut: IsSignedOut,
    private val backgroundSession: BackgroundSession,
    private val synchronizers: List<Synchronizer>,
    private val snapshotPuller: SnapshotPuller,
) : SyncOnce {
    private val logger = Logger.withTag(LOG_TAG)

    /*
     * Why: a cold process has no session until the saved one loads, and isSignedOut waits for it. mapLatest then drops
     * a sync whose account signs out or changes halfway: another account must not get what this one had pending, and
     * clearing the old account's data is SyncCoordinator's job, so the next call syncs the new one. It also drops one
     * the client lost the session of halfway: the app may go to the background, and the rest would go out as anonymous.
     */
    override suspend fun invoke(): SyncOnceResult {
        if (isSignedOut()) return SyncOnceResult.NOT_SIGNED_IN
        if (!backgroundSession.prepare()) return SyncOnceResult.FAILED
        val userId = observeAuthenticatedSession().first()?.userId
        return combine(
            observeAuthenticatedSession(),
            backgroundSession.observeIsHeld(),
        ) { session, isHeld -> session.takeIf { isHeld } }
            .mapLatest { session ->
                when {
                    session != null && session.userId == userId -> syncAll()
                    isSignedOut() -> SyncOnceResult.NOT_SIGNED_IN
                    else -> SyncOnceResult.FAILED
                }
            }.first()
    }

    // Why: the session may drop right before this is cancelled, which leaves the last pulls empty.
    private suspend fun syncAll(): SyncOnceResult {
        val isPushed = sendAllPending()
        val isPulled = snapshotPuller.fetchAndApplyAll(isFetchTrusted = backgroundSession::isHeld)
        return if (isPushed && isPulled && backgroundSession.isHeld()) {
            SyncOnceResult.COMPLETED
        } else {
            SyncOnceResult.FAILED
        }
    }

    // Why: unlike PushAllPending, a dataset that fails doesn't hold the others back: nothing is wiped after this.
    private suspend fun sendAllPending(): Boolean = coroutineScope {
        synchronizers
            .map { synchronizer ->
                async {
                    suspendRunCatching { runFailingOnTimeout(synchronizer::pushPendingOnce) }
                        .onFailure { error -> logger.e(error) { "Failed to push pending changes" } }
                        .isSuccess
                }
            }.awaitAll()
            .all { isSuccess -> isSuccess }
    }

    private companion object {
        const val LOG_TAG = "Sync"
    }
}
