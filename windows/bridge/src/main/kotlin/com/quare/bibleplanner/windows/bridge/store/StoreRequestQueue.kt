package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

// Why: what the shared code asks the app before its screen opens waits for it, as the player's commands do.
internal class StoreRequestQueue {
    // Why: a screen that never opens would otherwise leave every request here for as long as the app runs.
    private val channel = Channel<StoreRequest>(
        capacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val lastId = AtomicInteger()
    private val pendingRequests = ConcurrentHashMap<Int, PendingStoreRequest>()

    // Why: without the ones whoever asked gave up on before the app could see them.
    val requests: Flow<StoreRequest> = channel
        .receiveAsFlow()
        .filter { request -> pendingRequests.containsKey(request.id) }
        .onEach { request -> pendingRequests[request.id]?.onDelivered?.invoke() }

    // Why: no time limit of its own, since how long an answer may take depends on what is asked.
    suspend fun request(
        onDelivered: () -> Unit = {},
        createRequest: (id: Int) -> StoreRequest,
    ): StoreAnswer {
        val id = lastId.incrementAndGet()
        val answer = CompletableDeferred<StoreAnswer>()
        pendingRequests[id] = PendingStoreRequest(
            answer = answer,
            onDelivered = onDelivered,
        )
        return try {
            channel.trySend(createRequest(id))
            answer.await()
        } finally {
            pendingRequests.remove(id)
        }
    }

    fun answer(answer: StoreAnswer) {
        pendingRequests[answer.id]?.answer?.complete(answer)
    }
}
