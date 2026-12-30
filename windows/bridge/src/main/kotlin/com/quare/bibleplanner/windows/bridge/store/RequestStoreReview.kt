package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the Store tells a failure soon but a dialog that came up only once the person closes it, which can take minutes.
 * Whoever asks records the prompt after this returns, so a request the app got and hasn't answered by the limit counts
 * as shown: waiting for the person would lose the record of a screen closed or an app quit meanwhile.
 */
internal class RequestStoreReview(
    private val queue: StoreRequestQueue,
    private val appForegroundStateHolder: AppForegroundStateHolder,
) : RequestInAppReview {
    private val timeout: Duration = 20.seconds

    override suspend fun invoke(): Boolean {
        // Why: a day read on another device can reach a milestone with nobody looking at this one.
        if (!appForegroundStateHolder.isForeground.value) return false
        val wasDelivered = AtomicBoolean(false)
        val answer = withTimeoutOrNull(timeout) {
            queue.request(
                onDelivered = { wasDelivered.set(true) },
                createRequest = StoreRequest::Review,
            )
        }
        return if (answer == null) wasDelivered.get() else (answer as? StoreAnswer.Review)?.wasShown == true
    }
}
