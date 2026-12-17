package com.quare.bibleplanner.core.provider.billing.domain.repository

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakePendingPlanChangeRepository(
    initial: PendingPlanChange?,
) : PendingPlanChangeRepository {
    val pendingPlanChange = MutableStateFlow(initial)

    val saves = mutableListOf<PendingPlanChange>()

    var clearCount: Int = 0
        private set

    override fun observe(): Flow<PendingPlanChange?> = pendingPlanChange

    override suspend fun save(pendingPlanChange: PendingPlanChange) {
        saves += pendingPlanChange
        this.pendingPlanChange.value = pendingPlanChange
    }

    override suspend fun clear() {
        clearCount++
        pendingPlanChange.value = null
    }
}
