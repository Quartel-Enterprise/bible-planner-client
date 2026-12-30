package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

// Why: what the shared code asks the app before its screen opens waits for it, as the player's commands do.
internal class StoreRequestQueue {
    private val channel = Channel<StoreRequest>(Channel.UNLIMITED)
    private val lastId = AtomicInteger()
    private val pendingAnswers = ConcurrentHashMap<Int, CompletableDeferred<StoreAnswer>>()

    // Why: without the ones whoever asked gave up on before the app could see them.
    val requests: Flow<StoreRequest> = channel
        .receiveAsFlow()
        .filter { request -> pendingAnswers.containsKey(request.id) }

    // Why: no time limit of its own, since how long an answer may take depends on what is asked.
    suspend fun request(createRequest: (id: Int) -> StoreRequest): StoreAnswer {
        val id = lastId.incrementAndGet()
        val answer = CompletableDeferred<StoreAnswer>()
        pendingAnswers[id] = answer
        return try {
            channel.trySend(createRequest(id))
            answer.await()
        } finally {
            pendingAnswers.remove(id)
        }
    }

    fun answer(answer: StoreAnswer) {
        pendingAnswers[answer.id]?.complete(answer)
    }
}
