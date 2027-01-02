package com.quare.bibleplanner.core.provider.billing.domain.model

// Why: the Pro subscription as a store's SDK gives it, active or ended; each SDK has types of its own for the same data.
internal data class StoreSubscription(
    val productIdentifier: String,
    val isActive: Boolean,
    val willRenew: Boolean,
    val purchaseTimestamp: Long?,
    val expirationTimestamp: Long?,
    val gracePeriodEndTimestamp: Long?,
    val unsubscribeTimestamp: Long?,
    val billingIssueTimestamp: Long?,
    val store: PurchaseStore?,
    val managementUrl: String?,
)
