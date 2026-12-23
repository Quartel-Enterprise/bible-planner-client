package com.quare.bibleplanner.feature.logout.domain.usecase

import com.quare.bibleplanner.core.devices.domain.usecase.SignOutWatches
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/*
 * Why: pending changes are flushed while still authenticated; a failed flush aborts logout so
 * unsynced changes are not lost, unless the user chose to sign out anyway (shouldFlushPending). The watches leave here
 * and not in EndSession, since a phone signed out from another device leaves them connected.
 */
class LogoutUseCase(
    private val flushPendingChanges: FlushPendingChangesUseCase,
    private val signOutWatches: SignOutWatches,
    private val endSession: EndSession,
) : Logout {
    override fun invoke(shouldFlushPending: Boolean): Flow<LogoutProgress> = flow {
        if (shouldFlushPending) {
            emit(LogoutProgress.InProgress(LogoutPhase.SYNCING))
            val flushError = flushPendingChanges().exceptionOrNull()
            if (flushError != null) {
                emit(LogoutProgress.Finished(Result.failure(LogoutFlushFailedException(flushError))))
                return@flow
            }
        }
        emit(LogoutProgress.InProgress(LogoutPhase.ENDING_SESSION))
        signOutWatches()
        emit(LogoutProgress.Finished(endSession()))
    }
}
