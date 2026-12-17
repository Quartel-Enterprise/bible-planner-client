package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the store decides when a new plan starts. Google Play moves the subscription at once (charged at the renewal);
 * the App Store does it at once only for a plan of a higher level, and otherwise at the renewal without telling the
 * app. So the outcome is read from the subscription the store reports after the purchase, and a change it didn't
 * apply yet is kept as scheduled.
 */
internal class ChangeSubscriptionPlanUseCase(
    private val getOfferings: GetOfferingsResultUseCase,
    private val getPlanChangePurchaseResult: GetPlanChangePurchaseResultUseCase,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
) : ChangeSubscriptionPlan {
    // Why: the store's update of the subscription reaches the app a moment after its purchase sheet closes.
    private val appliedChangeWait = 5.seconds

    override suspend fun invoke(targetPlan: ProPlanType): Result<PlanChangeOutcome> = suspendRunCatching {
        val current = getCurrentPro()
        val packageType = targetPlan.toPackageType() ?: error("No plan to change to")
        val storePackage = getOfferings()
            .getOrThrow()
            .firstOrNull { storePackage -> storePackage.type == packageType }
            ?: error("No package sells the $targetPlan plan")
        getPlanChangePurchaseResult(
            storePackage = storePackage,
            oldProductIdentifier = current.productIdentifier,
        ).getOrThrow()
        val effectiveDate = current.expirationDate
        // Why: Google Play replaces the plan at once (WITHOUT_PRORATION), however late RevenueCat reports it.
        if (current.store == PurchaseStore.PLAY_STORE || effectiveDate == null) {
            pendingPlanChangeRepository.clear()
            return@suspendRunCatching PlanChangeOutcome.APPLIED
        }
        // Why: saved before the wait, so leaving the screen during it still keeps the change the store scheduled.
        pendingPlanChangeRepository.save(
            PendingPlanChange(
                targetPlan = targetPlan,
                fromProductIdentifier = current.productIdentifier,
                effectiveDate = effectiveDate,
            ),
        )
        val applied = withTimeoutOrNull(appliedChangeWait) {
            getSubscriptionStatusFlow()
                .filterIsInstance<SubscriptionStatus.Pro>()
                .first { status -> status.planType == targetPlan }
        }
        if (applied != null) {
            pendingPlanChangeRepository.clear()
            PlanChangeOutcome.APPLIED
        } else {
            PlanChangeOutcome.SCHEDULED
        }
    }

    private suspend fun getCurrentPro(): SubscriptionStatus.Pro = getSubscriptionStatusFlow()
        .first { status -> status != null } as? SubscriptionStatus.Pro
        ?: error("No subscription to change")

    private fun ProPlanType.toPackageType(): StorePackageType? = when (this) {
        ProPlanType.MONTHLY -> StorePackageType.MONTHLY
        ProPlanType.ANNUAL -> StorePackageType.ANNUAL
        ProPlanType.UNKNOWN -> null
    }
}
