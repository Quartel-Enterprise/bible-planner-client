package com.quare.bibleplanner.core.provider.billing.domain.model

sealed interface SubscriptionStatus {
    // Why: a renewal the store couldn't charge, null once the payment goes through.
    val failedPayment: FailedPayment?

    data object Free : SubscriptionStatus {
        override val failedPayment: FailedPayment? = null
    }

    /*
     * Why: no longer Pro, since the extra days ended with the renewal unpaid. The stores keep trying to charge it for a
     * while, and Pro comes back by itself when one of them succeeds.
     */
    data class EndedByFailedPayment(
        override val productIdentifier: String,
        override val store: PurchaseStore?,
        override val managementUrl: String?,
        override val failedPayment: FailedPayment,
    ) : SubscriptionStatus,
        PurchasedSubscription

    data class Pro(
        val planType: ProPlanType,
        override val productIdentifier: String,
        /*
         * Why: both are instants (epoch milliseconds), read as a date only where a screen shows them. A date in the
         * device's time zone would mean another instant after a trip, and move the renewal a plan change is kept for.
         */
        val purchaseTimestamp: Long?,
        val expirationTimestamp: Long?,
        // Why: whether the subscriber left the renewal on, which a payment that failed doesn't change.
        val willRenew: Boolean,
        override val store: PurchaseStore?,
        override val managementUrl: String?,
        override val failedPayment: FailedPayment?,
    ) : SubscriptionStatus,
        PurchasedSubscription
}
