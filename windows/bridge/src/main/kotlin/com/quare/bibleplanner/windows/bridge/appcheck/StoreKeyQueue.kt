package com.quare.bibleplanner.windows.bridge.appcheck

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: what the shared code asks the app before its screen opens waits for it, as the player's commands do.
internal class StoreKeyQueue {
    private val timeout: Duration = 20.seconds

    // Why: only the last one matters, since whoever asked for the ones before gave up on them.
    private val channel = Channel<StoreKeyRequest>(Channel.CONFLATED)
    private val lock = Any()
    private var lastId = 0
    private var pending: CompletableDeferred<String?>? = null

    val requests: Flow<StoreKeyRequest> = channel.receiveAsFlow()

    suspend fun request(ticket: String): String? {
        val answer = CompletableDeferred<String?>()
        val id = synchronized(lock) {
            pending = answer
            ++lastId
        }
        channel.trySend(
            StoreKeyRequest(
                id = id,
                ticket = ticket,
            ),
        )
        return withTimeoutOrNull(timeout) { answer.await() }
    }

    fun answer(answer: StoreKeyAnswer) {
        // Why: a late answer to a request that timed out must not pass for the next one's.
        synchronized(lock) { pending.takeIf { answer.id == lastId } }?.complete(answer.key)
    }
}
