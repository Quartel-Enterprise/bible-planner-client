package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.feature.read.domain.repository.PhraseHintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakePhraseHintRepository(
    isInitiallyPending: Boolean,
) : PhraseHintRepository {
    private val isPending = MutableStateFlow(isInitiallyPending)

    override fun observeIsPending(): Flow<Boolean> = isPending

    override suspend fun setAsSeen() {
        isPending.value = false
    }
}
