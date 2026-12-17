package com.quare.bibleplanner.core.provider.billing.data.storekit

// Why: the current offering's packages, or the error that kept RevenueCat from loading them.
data class MacStoreOfferings(
    val packages: List<MacStorePackage>,
    val error: MacStoreError?,
)
