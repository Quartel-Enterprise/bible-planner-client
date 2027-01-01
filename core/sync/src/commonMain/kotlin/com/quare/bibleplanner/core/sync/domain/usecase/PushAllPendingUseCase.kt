package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal class PushAllPendingUseCase(
    private val backgroundSession: BackgroundSession,
    private val synchronizers: List<Synchronizer>,
) : PushAllPending {
    /*
     * Why: pushed concurrently to keep the logout flush within its timeout; one failure
     * cancels the rest and propagates so logout aborts and pending data is retried. So does a client without the
     * session, whose pushes would go out as anonymous.
     */
    override suspend fun invoke() {
        check(backgroundSession.isHeld()) { "The client holds no session to push with" }
        coroutineScope {
            synchronizers
                .map { synchronizer -> async { synchronizer.pushPendingOnce() } }
                .awaitAll()
        }
    }
}
