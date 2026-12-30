package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * Why: the Store only answers once the person closes its dialog, and whoever asks stops until then, so the wait has a
 * limit. The app tells a request that failed at once, so past the limit the dialog of one it got is still up: it was shown.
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
            var wasDelivered = false
            val answer = withTimeoutOrNull(timeout) {
                queue.request(
                    onDelivered = { wasDelivered = true },
                    createRequest = StoreRequest::Review,
                )
            }
            if (answer == null) wasDelivered else (answer as? StoreAnswer.Review)?.wasShown == true
        } finally {
            mutex.unlock()
        }
    }
}
