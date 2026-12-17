package com.quare.bibleplanner.core.provider.billing.domain.model

/*
 * Why: a plan can only be changed by the store and the app that sold it. Each app knows its own store and the products
 * it sells: an iPhone subscription and a Mac one are both App Store, yet only the iPhone app can change the first.
 */
interface AppSubscriptionCatalog {
    val store: PurchaseStore

    fun isSold(productIdentifier: String): Boolean
}
