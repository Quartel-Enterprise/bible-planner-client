package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchAccountRepository(
    state: WatchAccountState,
) : WatchAccountRepository {
    val state = MutableStateFlow(state)

    override fun observeState(): Flow<WatchAccountState> = state

    override suspend fun setState(state: WatchAccountState) {
        this.state.value = state
    }
}
