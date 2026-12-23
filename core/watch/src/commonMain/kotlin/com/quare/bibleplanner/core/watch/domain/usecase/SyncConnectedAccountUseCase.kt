package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedVersionSync
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class SyncConnectedAccountUseCase(
    private val watchAccountRepository: WatchAccountRepository,
    private val observeSync: ObserveSync,
    private val observeSelectedVersionSync: ObserveSelectedVersionSync,
    private val watchDataLock: WatchDataLock,
) : SyncConnectedAccount {
    // Why: an account signs in before the data of the previous one is erased, and must not get what it had pending.
    override suspend fun invoke() {
        watchAccountRepository
            .observeState()
            .map { state -> state == WatchAccountState.CONNECTED }
            .distinctUntilChanged()
            .collectLatest { isConnected -> if (isConnected) watchDataLock.hold(::syncAccount) }
    }

    // Why: the version stops with the sync, or it would offer the erased account's version while its data is erased.
    private suspend fun syncAccount() {
        coroutineScope {
            launch { observeSync() }
            launch { observeSelectedVersionSync() }
        }
    }
}
