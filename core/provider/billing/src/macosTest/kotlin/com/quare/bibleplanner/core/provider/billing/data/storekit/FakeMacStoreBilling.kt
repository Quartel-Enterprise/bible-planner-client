package com.quare.bibleplanner.core.provider.billing.data.storekit

import kotlin.concurrent.Volatile

internal class FakeMacStoreBilling : MacStoreBilling {
    var offerings: MacStoreOfferings = MacStoreOfferings(
        packages = emptyList(),
        error = null,
    )
    var purchaseError: MacStoreError? = null
    var restoreResult: MacStoreRestoreResult = MacStoreRestoreResult(
        customerInfo = null,
        error = null,
    )

    // Why: a test may change the answer while the source asks from Dispatchers.Default.
    @Volatile
    var customerInfoByPolicy: Map<MacStoreFetchPolicy, MacStoreCustomerInfo?> = emptyMap()

    val purchasedPackageIdentifiers = mutableListOf<String>()
    val loggedInUserIds = mutableListOf<String>()
    var logOutCount = 0
        private set
    val firebaseAppInstanceIds = mutableListOf<String?>()

    // Why: the source under test calls these from Dispatchers.Default while the test thread reads them.
    @Volatile
    var requestedFetchPolicies: List<MacStoreFetchPolicy> = emptyList()
        private set

    @Volatile
    var customerInfoListener: MacStoreCustomerInfoListener? = null
        private set

    @Volatile
    var customerInfoListenerChanges: List<MacStoreCustomerInfoListener?> = emptyList()
        private set

    override fun configure(apiKey: String) {
        error("unused")
    }

    override suspend fun getOfferings(): MacStoreOfferings = offerings

    override suspend fun getPurchaseError(packageIdentifier: String): MacStoreError? {
        purchasedPackageIdentifiers += packageIdentifier
        return purchaseError
    }

    override suspend fun restorePurchases(): MacStoreRestoreResult = restoreResult

    override suspend fun getCustomerInfo(fetchPolicy: MacStoreFetchPolicy): MacStoreCustomerInfo? {
        requestedFetchPolicies = requestedFetchPolicies + fetchPolicy
        return customerInfoByPolicy[fetchPolicy]
    }

    override suspend fun logIn(appUserId: String) {
        loggedInUserIds += appUserId
    }

    override suspend fun logOut() {
        logOutCount++
    }

    override fun setFirebaseAppInstanceId(firebaseAppInstanceId: String?) {
        firebaseAppInstanceIds += firebaseAppInstanceId
    }

    override fun setCustomerInfoListener(listener: MacStoreCustomerInfoListener?) {
        customerInfoListener = listener
        customerInfoListenerChanges = customerInfoListenerChanges + listener
    }
}
