package com.quare.bibleplanner.core.watch.domain.usecase

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/*
 * Why: the syncs stop a moment after the account stops counting as connected, and one still running while its data is
 * erased would write some of it back, such as its Bible version, which the next account would then get.
 */
internal class WatchDataLock {
    private val mutex = Mutex()

    suspend fun hold(block: suspend () -> Unit) {
        mutex.withLock { block() }
    }
}
