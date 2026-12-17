package com.quare.bibleplanner.core.provider.billing.domain.repository

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import kotlinx.coroutines.flow.Flow

interface PendingPlanChangeRepository {
    fun observe(): Flow<PendingPlanChange?>

    suspend fun save(pendingPlanChange: PendingPlanChange)

    suspend fun clear()
}
