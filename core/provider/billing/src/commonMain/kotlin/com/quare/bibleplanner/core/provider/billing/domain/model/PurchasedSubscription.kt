package com.quare.bibleplanner.core.provider.billing.domain.model

// Why: what a subscription keeps whether it is active or a failed payment ended it, for what only needs to find its store.
interface PurchasedSubscription {
    // Why: the store's own ID of the plan, which a plan change hands to the store as the one it replaces.
    val productIdentifier: String
    val store: PurchaseStore?

    // Why: the page where the store lets the subscriber change or cancel it, when the store has one to hand out.
    val managementUrl: String?
}
