package com.quare.bibleplanner.core.provider.billing.domain.model

sealed interface SubscriptionStatus {
    data object Free : SubscriptionStatus

    data class Pro(
        val planType: ProPlanType,
        // Why: the store's own ID of the plan, which a plan change hands to the store as the one it replaces.
        val productIdentifier: String,
        /*
         * Why: both are instants (epoch milliseconds), read as a date only where a screen shows them. A date in the
         * device's time zone would mean another instant after a trip, and move the renewal a plan change is kept for.
         */
        val purchaseTimestamp: Long?,
        val expirationTimestamp: Long?,
        val willRenew: Boolean,
        val store: PurchaseStore?,
        // Why: the page where the store lets the subscriber change or cancel it, when the store has one to hand out.
        val managementUrl: String?,
    ) : SubscriptionStatus
}
