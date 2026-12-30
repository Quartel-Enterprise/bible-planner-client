package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * Why: the Store only answers once the person closes its dialog, and whoever asks stops until then, the reading plan's
 * progress included. The limit is for an answer that never comes, which counts as a review that wasn't asked for.
 */
internal class RequestStoreReview(
    private val queue: StoreRequestQueue,
) : RequestInAppReview {
    private val timeout: Duration = 5.minutes
    private val mutex = Mutex()

    // Why: one reading can reach two milestones at once, and the second would ask again over the first one's dialog.
    override suspend fun invoke(): Boolean {
        if (!mutex.tryLock()) return false
        return try {
            val answer = withTimeoutOrNull(timeout) { queue.request(StoreRequest::Review) }
            (answer as? StoreAnswer.Review)?.wasShown == true
        } finally {
            mutex.unlock()
        }
    }
}
