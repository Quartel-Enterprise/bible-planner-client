package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: the store decides when a new plan starts. Google Play moves the subscription at once (the annual plan charged
 * today, the monthly one at the renewal). The App Store moves at once to the annual plan, a level above the monthly
 * one, and to the monthly plan only at the renewal, without telling the app. So a move to monthly on the App Store is
 * read from the plan the store reports right after the purchase, and kept as scheduled while it isn't applied yet.
 */
internal class ChangeSubscriptionPlanUseCase(
    private val purchasePlanReplacingCurrent: PurchasePlanReplacingCurrentUseCase,
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
) : ChangeSubscriptionPlan {
    override suspend fun invoke(targetPlan: ProPlanType): Result<PlanChangeOutcome> = suspendRunCatching {
        val purchase = purchasePlanReplacingCurrent { targetPlan }
        val current = purchase.current
        val effectiveTimestamp = current.expirationTimestamp
        /*
         * Why: Google Play replaces the plan at once in both directions, and both stores move up to annual at once,
         * whatever RevenueCat reported yet; a late report must not turn a year charged today into a scheduled change.
         */
        val isApplied = current.store == PurchaseStore.PLAY_STORE ||
            targetPlan == ProPlanType.ANNUAL ||
            purchase.reportedPlan == targetPlan
        if (isApplied || effectiveTimestamp == null) {
            pendingPlanChangeRepository.clear()
            PlanChangeOutcome.APPLIED
        } else {
            pendingPlanChangeRepository.save(
                PendingPlanChange(
                    targetPlan = targetPlan,
                    fromProductIdentifier = current.productIdentifier,
                    effectiveTimestamp = effectiveTimestamp,
                ),
            )
            PlanChangeOutcome.SCHEDULED
        }
    }
}
