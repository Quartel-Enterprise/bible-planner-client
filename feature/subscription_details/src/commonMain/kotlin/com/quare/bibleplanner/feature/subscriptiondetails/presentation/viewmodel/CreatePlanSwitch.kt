package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

private const val MONTHS_IN_YEAR = 12
private const val PERCENT = 100

// Why: the other plan, when this app can switch the subscription to it.
internal fun createPlanSwitchOrNull(
    status: SubscriptionStatus.Pro,
    management: SubscriptionManagement,
    hasPendingChange: Boolean,
    packages: List<StorePackage>?,
): PlanSwitchUiModel? {
    val target = status.planType.toOtherPlan() ?: return null
    val isPlay = status.store == PurchaseStore.PLAY_STORE
    val toAnnual = target == ProPlanType.ANNUAL
    val canSwitchHere = management == SubscriptionManagement.IN_APP || management == SubscriptionManagement.PORTAL
    // Why: a switch charges the same payment that just failed.
    val isRenewing = status.willRenew && status.failedPayment == null
    if (!canSwitchHere || !isRenewing || hasPendingChange) return null
    val monthly = packages?.firstOrNull { it.type == StorePackageType.MONTHLY }
    val annual = packages?.firstOrNull { it.type == StorePackageType.ANNUAL }
    val targetPackage = if (toAnnual) annual else monthly
    return PlanSwitchUiModel(
        targetPlan = target,
        targetPriceText = targetPackage?.priceString,
        savingsPercent = calculateAnnualSavingsPercent(
            monthly = monthly,
            annual = annual,
        ).takeIf { toAnnual },
        timing = when {
            management == SubscriptionManagement.PORTAL -> PlanSwitchTiming.IN_PORTAL
            isPlay && toAnnual -> PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED
            isPlay -> PlanSwitchTiming.SWITCHED_NOW_BILLED_AT_RENEWAL
            toAnnual -> PlanSwitchTiming.CHARGED_TODAY_REST_REFUNDED
            else -> PlanSwitchTiming.AT_NEXT_RENEWAL
        },
    )
}

private fun calculateAnnualSavingsPercent(
    monthly: StorePackage?,
    annual: StorePackage?,
): Int? {
    if (monthly == null || annual == null || monthly.priceMicros <= 0) return null
    val twelveMonths = monthly.priceMicros * MONTHS_IN_YEAR
    // Why: rounded down like the paywall's, so both pages promise the same saving for the same prices.
    val percent = ((twelveMonths - annual.priceMicros) * PERCENT / twelveMonths.toDouble()).toInt()
    return percent.takeIf { it > 0 }
}

private fun ProPlanType.toOtherPlan(): ProPlanType? = when (this) {
    ProPlanType.MONTHLY -> ProPlanType.ANNUAL
    ProPlanType.ANNUAL -> ProPlanType.MONTHLY
    ProPlanType.UNKNOWN -> null
}
