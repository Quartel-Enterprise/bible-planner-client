package com.quare.bibleplanner.core.provider.billing.data.storekit

data class MacStoreCustomerInfo(
    val activeEntitlements: List<MacStoreEntitlement>,
    val managementUrl: String?,
    // Why: keyed by product identifier, the page each subscription's own store hands out to manage it.
    val subscriptionManagementUrls: Map<String, String>,
)
