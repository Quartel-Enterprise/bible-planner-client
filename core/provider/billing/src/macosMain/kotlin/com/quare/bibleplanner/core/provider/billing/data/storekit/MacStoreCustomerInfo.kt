package com.quare.bibleplanner.core.provider.billing.data.storekit

data class MacStoreCustomerInfo(
    // Why: the ones that ended too, which say whether a failed payment ended them.
    val entitlements: List<MacStoreEntitlement>,
    val managementUrl: String?,
    // Why: keyed by product identifier, the page each subscription's own store hands out to manage it.
    val subscriptionManagementUrls: Map<String, String>,
    // Why: keyed by product identifier too, until when a store keeps a subscription whose payment failed.
    val gracePeriodEndsMillis: Map<String, Long>,
)
