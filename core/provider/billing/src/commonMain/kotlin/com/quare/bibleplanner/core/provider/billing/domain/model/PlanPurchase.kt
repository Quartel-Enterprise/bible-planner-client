package com.quare.bibleplanner.core.provider.billing.domain.model

internal data class PlanPurchase(
    val current: SubscriptionStatus.Pro,
    // Why: the plan the store reported right after the purchase, null when it reported none.
    val reportedPlan: ProPlanType?,
)
