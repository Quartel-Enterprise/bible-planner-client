package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import kotlinx.coroutines.flow.Flow

fun interface ObservePendingPlanChange {
    operator fun invoke(): Flow<PendingPlanChange?>
}
