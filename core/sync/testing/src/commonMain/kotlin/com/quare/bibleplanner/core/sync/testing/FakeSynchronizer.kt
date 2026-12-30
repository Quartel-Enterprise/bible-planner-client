package com.quare.bibleplanner.core.sync.testing

import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * One synced dataset held as two lists: [pending] is what this device still has to send and [remote] what the server
 * holds. A push moves the first into the second, and a pulled snapshot copies the second into [local].
 */
class FakeSynchronizer(
    pending: List<String> = emptyList(),
    remote: List<String> = emptyList(),
) : Synchronizer {
    val pending = MutableStateFlow(pending)
    val remote = MutableStateFlow(remote)
    val local = MutableStateFlow(pending)

    val seeds = mutableListOf<Long>()
    var pushCount = 0
    var fetchCount = 0
    var pushLoopCount = 0
    var realtimeCount = 0
    var clearCount = 0

    var pushError: Throwable? = null
    var fetchError: Throwable? = null
    var applyError: Throwable? = null

    // Each holds its request while closed, for what happens before the server answers it.
    val isPushGateOpen = MutableStateFlow(true)
    val isFetchGateOpen = MutableStateFlow(true)

    override suspend fun seed(now: Long) {
        seeds += now
    }

    override suspend fun runPushLoop() {
        pushLoopCount++
        awaitCancellation()
    }

    override suspend fun pushPendingOnce() {
        pushCount++
        val sent = pending.value
        isPushGateOpen.first { isOpen -> isOpen }
        pushError?.let { error -> throw error }
        remote.value = (remote.value + sent).distinct()
        pending.value -= sent.toSet()
    }

    override suspend fun observeRealtime() {
        realtimeCount++
        awaitCancellation()
    }

    override suspend fun fetchSnapshot(): FetchedSnapshot {
        fetchCount++
        val fetched = remote.value
        isFetchGateOpen.first { isOpen -> isOpen }
        fetchError?.let { error -> throw error }
        return FetchedSnapshot { _ ->
            applyError?.let { error -> throw error }
            local.value = (local.value + fetched).distinct()
        }
    }

    override suspend fun clearLocal() {
        clearCount++
        pending.value = emptyList()
        local.value = emptyList()
    }
}
