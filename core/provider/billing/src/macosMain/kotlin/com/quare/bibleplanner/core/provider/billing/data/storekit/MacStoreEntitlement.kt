package com.quare.bibleplanner.core.provider.billing.data.storekit

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

data class MacStoreEntitlement(
    val identifier: String,
    val productIdentifier: String,
    val latestPurchaseDateMillis: Long?,
    val expirationDateMillis: Long?,
    val isActive: Boolean,
    val willRenew: Boolean,
    val unsubscribeDetectedAtMillis: Long?,
    val billingIssueDetectedAtMillis: Long?,
    val store: PurchaseStore?,
)
