package com.quare.bibleplanner.core.provider.billing.data.storekit

/*
 * Why: RevenueCat's Kotlin SDK has no macOS artifact, so the Mac app buys through RevenueCat's Apple SDK in Swift,
 * which implements this and hands it to initializeKoinForMacos. Nothing here throws: a failure comes back as a
 * MacStoreError, which Kotlin maps to the BillingException the paywall shows.
 */
interface MacStoreBilling {
    fun configure(apiKey: String)

    suspend fun getOfferings(): MacStoreOfferings

    // Why: null once the store took the payment, so RevenueCat has granted the entitlement.
    suspend fun getPurchaseError(packageIdentifier: String): MacStoreError?

    suspend fun restorePurchases(): MacStoreRestoreResult

    // Why: null when RevenueCat can't tell, offline with nothing cached.
    suspend fun getCustomerInfo(fetchPolicy: MacStoreFetchPolicy): MacStoreCustomerInfo?

    suspend fun logIn(appUserId: String)

    suspend fun logOut()

    fun setFirebaseAppInstanceId(firebaseAppInstanceId: String?)

    // Why: null stops the updates; RevenueCat keeps a single listener, as its delegate.
    fun setCustomerInfoListener(listener: MacStoreCustomerInfoListener?)
}
