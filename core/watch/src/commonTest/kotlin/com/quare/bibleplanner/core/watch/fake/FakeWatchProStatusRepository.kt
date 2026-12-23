package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchProStatusRepository(
    isPro: Boolean,
) : WatchProStatusRepository {
    val isProState: MutableStateFlow<Boolean> = MutableStateFlow(isPro)

    override fun observeIsPro(): Flow<Boolean> = isProState

    override suspend fun isPro(): Boolean = isProState.value

    override suspend fun clear() {
        isProState.value = false
    }
}
