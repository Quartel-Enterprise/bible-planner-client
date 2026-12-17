package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: the App Store drops a change scheduled for the renewal when the subscriber picks the current plan again, so
 * undoing it is buying the plan they are on.
 */
internal class UndoSubscriptionPlanChangeUseCase(
    private val purchasePlanReplacingCurrent: PurchasePlanReplacingCurrentUseCase,
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
) : UndoSubscriptionPlanChange {
    override suspend fun invoke(): Result<Unit> = suspendRunCatching {
        purchasePlanReplacingCurrent { current -> current.planType }
        pendingPlanChangeRepository.clear()
    }
}
