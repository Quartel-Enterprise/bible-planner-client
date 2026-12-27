package com.quare.bibleplanner.core.provider.billing.data.config

/*
 * Why: offeringId is null for the project's current offering, which the website sells. checkoutPlatform goes with the
 * purchase to RevenueCat's webhooks and to the Stripe customer, and is null for the website, which sends none.
 */
internal data class DesktopBillingConfig(
    val apiKey: String,
    val purchaseLink: String,
    val offeringId: String?,
    val checkoutPlatform: String?,
) {
    val isEntitlementReadEnabled: Boolean
        get() = apiKey.isNotBlank()

    val isPurchaseEnabled: Boolean
        get() = isEntitlementReadEnabled && purchaseLink.isNotBlank()
}
