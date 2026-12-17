package com.quare.bibleplanner.core.provider.billing.domain.model

import kotlinx.datetime.LocalDateTime

sealed interface SubscriptionStatus {
    data object Free : SubscriptionStatus

    data class Pro(
        val planType: ProPlanType,
        // Why: the store's own ID of the plan, which a plan change hands to the store as the one it replaces.
        val productIdentifier: String,
        val purchaseDate: LocalDateTime?,
        val expirationDate: LocalDateTime?,
        val willRenew: Boolean,
        val store: PurchaseStore?,
        // Why: the page where the store lets the subscriber change or cancel it, when the store has one to hand out.
        val managementUrl: String?,
    ) : SubscriptionStatus
}
