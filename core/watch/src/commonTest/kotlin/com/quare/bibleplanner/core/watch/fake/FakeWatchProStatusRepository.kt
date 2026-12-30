package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

internal class FakeWatchProStatusRepository(
    isPro: Boolean,
) : WatchProStatusRepository {
    val isProState: MutableStateFlow<Boolean> = MutableStateFlow(isPro)
    val isAnswering = MutableStateFlow(true)
    var fetchCount = 0
        private set

    override fun observeIsPro(): Flow<Boolean> = isProState

    override suspend fun loadIsPro(): Boolean = isProState.value

    override suspend fun fetchIsPro(): Boolean {
        fetchCount++
        isAnswering.first { isAnswering -> isAnswering }
        return isProState.value
    }

    override suspend fun clear() {
        isProState.value = false
    }
}
