package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchAccountRepository(
    state: WatchAccountState,
) : WatchAccountRepository {
    val state = MutableStateFlow(state)
    var lastUserId: String? = null

    override fun observeState(): Flow<WatchAccountState> = state

    override suspend fun setState(state: WatchAccountState) {
        this.state.value = state
    }

    override suspend fun setConnected(userId: String) {
        lastUserId = userId
        state.value = WatchAccountState.CONNECTED
    }

    override suspend fun getLastConnectedUserId(): String? = lastUserId
}
