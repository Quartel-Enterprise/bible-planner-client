package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.first

/*
 * Why: the App Store drops a change scheduled for the renewal when the subscriber picks the current plan again, so
 * undoing it is buying the plan they are on.
 */
internal class UndoSubscriptionPlanChangeUseCase(
    private val getOfferings: GetOfferingsResultUseCase,
    private val getPlanChangePurchaseResult: GetPlanChangePurchaseResultUseCase,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
) : UndoSubscriptionPlanChange {
    override suspend fun invoke(): Result<Unit> = suspendRunCatching {
        val current = getSubscriptionStatusFlow().first { status -> status != null } as? SubscriptionStatus.Pro
            ?: error("No subscription to keep")
        val packageType = when (current.planType) {
            ProPlanType.MONTHLY -> StorePackageType.MONTHLY
            ProPlanType.ANNUAL -> StorePackageType.ANNUAL
            ProPlanType.UNKNOWN -> error("No plan to keep")
        }
        val storePackage = getOfferings()
            .getOrThrow()
            .firstOrNull { storePackage -> storePackage.type == packageType }
            ?: error("No package sells the ${current.planType} plan")
        getPlanChangePurchaseResult(
            storePackage = storePackage,
            oldProductIdentifier = current.productIdentifier,
        ).getOrThrow()
        pendingPlanChangeRepository.clear()
    }
}
