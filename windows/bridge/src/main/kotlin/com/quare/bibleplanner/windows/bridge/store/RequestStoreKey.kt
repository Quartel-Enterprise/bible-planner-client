package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class RequestStoreKey(
    private val queue: StoreRequestQueue,
) {
    private val timeout: Duration = 20.seconds

    suspend operator fun invoke(ticket: String): String? {
        val answer = withTimeoutOrNull(timeout) {
            queue.request { id ->
                StoreRequest.Key(
                    id = id,
                    ticket = ticket,
                )
            }
        }
        return (answer as? StoreAnswer.Key)?.key
    }
}
