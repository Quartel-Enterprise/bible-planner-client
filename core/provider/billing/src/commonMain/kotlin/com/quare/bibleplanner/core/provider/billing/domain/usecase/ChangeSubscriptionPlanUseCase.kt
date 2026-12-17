package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: the store decides when a new plan starts. Google Play moves the subscription at once (charged at the renewal);
 * the App Store does it at once only for a plan of a higher level, and otherwise at the renewal without telling the
 * app. So the outcome is read from the plan the store reports right after the purchase, and a change it didn't apply
 * yet is kept as scheduled.
 */
internal class ChangeSubscriptionPlanUseCase(
    private val purchasePlanReplacingCurrent: PurchasePlanReplacingCurrentUseCase,
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
) : ChangeSubscriptionPlan {
    override suspend fun invoke(targetPlan: ProPlanType): Result<PlanChangeOutcome> = suspendRunCatching {
        val purchase = purchasePlanReplacingCurrent { targetPlan }
        val current = purchase.current
        val effectiveDate = current.expirationDate
        // Why: Google Play replaces the plan at once (WITHOUT_PRORATION), whatever RevenueCat reported yet.
        val isApplied = current.store == PurchaseStore.PLAY_STORE || purchase.reportedPlan == targetPlan
        if (isApplied || effectiveDate == null) {
            pendingPlanChangeRepository.clear()
            PlanChangeOutcome.APPLIED
        } else {
            pendingPlanChangeRepository.save(
                PendingPlanChange(
                    targetPlan = targetPlan,
                    fromProductIdentifier = current.productIdentifier,
                    effectiveDate = effectiveDate,
                ),
            )
            PlanChangeOutcome.SCHEDULED
        }
    }
}
