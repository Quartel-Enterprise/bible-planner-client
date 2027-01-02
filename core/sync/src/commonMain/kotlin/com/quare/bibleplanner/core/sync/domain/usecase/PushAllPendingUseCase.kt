package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest

@OptIn(ExperimentalCoroutinesApi::class)
internal class PushAllPendingUseCase(
    private val backgroundSession: BackgroundSession,
    private val synchronizers: List<Synchronizer>,
) : PushAllPending {
    /*
     * Why: the client may drop its session halfway, when the app goes to the background. The pushes left would go out
     * as anonymous, and some change nothing and still succeed, so the logout would erase what never went up.
     */
    override suspend fun invoke() {
        val isPushed = backgroundSession
            .observeIsHeld()
            .mapLatest { isHeld ->
                if (isHeld) {
                    pushAll()
                }
                isHeld && backgroundSession.isHeld()
            }.first()
        check(isPushed) { "The client holds no session to push with" }
    }

    /*
     * Why: pushed concurrently to keep the logout flush within its timeout; one failure
     * cancels the rest and propagates so logout aborts and pending data is retried.
     */
    private suspend fun pushAll() {
        coroutineScope {
            synchronizers
                .map { synchronizer -> async { synchronizer.pushPendingOnce() } }
                .awaitAll()
        }
    }
}
