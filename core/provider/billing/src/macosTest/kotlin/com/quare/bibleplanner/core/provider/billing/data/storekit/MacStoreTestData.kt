package com.quare.bibleplanner.core.provider.billing.data.storekit

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal const val TEST_PRO_ENTITLEMENT_ID = "Bible Planner Pro"
internal const val TEST_MAC_MONTHLY_PRODUCT_ID = "com.quare.bibleplanner.macos.premium.monthly"
internal const val TEST_MAC_ANNUAL_PRODUCT_ID = "com.quare.bibleplanner.macos.premium.annual"

internal fun createEntitlement(
    identifier: String = TEST_PRO_ENTITLEMENT_ID,
    productIdentifier: String = TEST_MAC_MONTHLY_PRODUCT_ID,
    latestPurchaseDateMillis: Long? = null,
    expirationDateMillis: Long? = null,
    willRenew: Boolean = true,
    store: PurchaseStore? = PurchaseStore.APP_STORE,
): MacStoreEntitlement = MacStoreEntitlement(
    identifier = identifier,
    productIdentifier = productIdentifier,
    latestPurchaseDateMillis = latestPurchaseDateMillis,
    expirationDateMillis = expirationDateMillis,
    willRenew = willRenew,
    store = store,
)

internal fun createCustomerInfo(
    activeEntitlements: List<MacStoreEntitlement> = emptyList(),
    managementUrl: String? = null,
    subscriptionManagementUrls: Map<String, String> = emptyMap(),
): MacStoreCustomerInfo = MacStoreCustomerInfo(
    activeEntitlements = activeEntitlements,
    managementUrl = managementUrl,
    subscriptionManagementUrls = subscriptionManagementUrls,
)

internal fun createProCustomerInfo(store: PurchaseStore? = PurchaseStore.APP_STORE): MacStoreCustomerInfo =
    createCustomerInfo(activeEntitlements = listOf(createEntitlement(store = store)))

internal fun createError(
    code: MacStoreErrorCode,
    message: String? = null,
): MacStoreError = MacStoreError(
    code = code,
    message = message,
)
