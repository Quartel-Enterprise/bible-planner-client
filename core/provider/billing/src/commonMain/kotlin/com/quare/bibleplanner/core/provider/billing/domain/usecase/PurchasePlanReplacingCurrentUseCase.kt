package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PlanPurchase
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import kotlinx.coroutines.flow.first

// Why: switching and undoing a switch both buy a plan of the subscription in place of the current product.
internal class PurchasePlanReplacingCurrentUseCase(
    private val getOfferings: GetOfferingsResultUseCase,
    private val getPlanChangePurchaseResult: GetPlanChangePurchaseResultUseCase,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
) {
    // Why: throws when there is no subscription, no plan or no package to buy, or the store refuses the purchase.
    suspend operator fun invoke(choosePlan: (SubscriptionStatus.Pro) -> ProPlanType): PlanPurchase {
        val current = getSubscriptionStatusFlow().first { status -> status != null } as? SubscriptionStatus.Pro
            ?: error("No subscription to change")
        val plan = choosePlan(current)
        val packageType = when (plan) {
            ProPlanType.MONTHLY -> StorePackageType.MONTHLY
            ProPlanType.ANNUAL -> StorePackageType.ANNUAL
            ProPlanType.UNKNOWN -> error("No plan to buy")
        }
        val storePackage = getOfferings()
            .getOrThrow()
            .firstOrNull { storePackage -> storePackage.type == packageType }
            ?: error("No package sells the $plan plan")
        val reportedPlan = getPlanChangePurchaseResult(
            storePackage = storePackage,
            oldProductIdentifier = current.productIdentifier,
        ).getOrThrow()
        return PlanPurchase(
            current = current,
            reportedPlan = reportedPlan,
        )
    }
}
