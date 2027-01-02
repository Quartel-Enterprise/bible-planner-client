package com.quare.bibleplanner.core.provider.billing.data.storekit

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal const val TEST_PRO_ENTITLEMENT_ID = "Bible Planner Pro"
internal const val TEST_MONTHLY_PRODUCT_ID = "com.quare.bibleplanner.premium.monthly"
internal const val TEST_ANNUAL_PRODUCT_ID = "com.quare.bibleplanner.premium.annual"

internal fun createEntitlement(
    identifier: String = TEST_PRO_ENTITLEMENT_ID,
    productIdentifier: String = TEST_MONTHLY_PRODUCT_ID,
    latestPurchaseDateMillis: Long? = null,
    expirationDateMillis: Long? = null,
    isActive: Boolean = true,
    willRenew: Boolean = true,
    unsubscribeDetectedAtMillis: Long? = null,
    billingIssueDetectedAtMillis: Long? = null,
    store: PurchaseStore? = PurchaseStore.APP_STORE,
): MacStoreEntitlement = MacStoreEntitlement(
    identifier = identifier,
    productIdentifier = productIdentifier,
    latestPurchaseDateMillis = latestPurchaseDateMillis,
    expirationDateMillis = expirationDateMillis,
    isActive = isActive,
    willRenew = willRenew,
    unsubscribeDetectedAtMillis = unsubscribeDetectedAtMillis,
    billingIssueDetectedAtMillis = billingIssueDetectedAtMillis,
    store = store,
)

internal fun createCustomerInfo(
    entitlements: List<MacStoreEntitlement> = emptyList(),
    managementUrl: String? = null,
    subscriptionManagementUrls: Map<String, String> = emptyMap(),
    gracePeriodEndsMillis: Map<String, Long> = emptyMap(),
): MacStoreCustomerInfo = MacStoreCustomerInfo(
    entitlements = entitlements,
    managementUrl = managementUrl,
    subscriptionManagementUrls = subscriptionManagementUrls,
    gracePeriodEndsMillis = gracePeriodEndsMillis,
)

internal fun createProCustomerInfo(store: PurchaseStore? = PurchaseStore.APP_STORE): MacStoreCustomerInfo =
    createCustomerInfo(entitlements = listOf(createEntitlement(store = store)))

internal fun createError(
    code: MacStoreErrorCode,
    message: String? = null,
): MacStoreError = MacStoreError(
    code = code,
    message = message,
)
