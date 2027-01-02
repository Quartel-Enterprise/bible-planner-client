package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.StoreSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.Store

internal class StoreSubscriptionStatusMapper(
    private val managementUrlMapper: ManagementUrlMapper,
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
    private val storeSubscriptionMapper: StoreSubscriptionMapper,
) {
    fun map(customerInfo: CustomerInfo): SubscriptionStatus {
        // Why: an entitlement that ended stays in RevenueCat's answer, with the failed payment that ended it.
        val entitlement = customerInfo.entitlements.all[PRO_ENTITLEMENT_ID] ?: return SubscriptionStatus.Free
        val subscription = customerInfo.subscriptionsByProductIdentifier[entitlement.productIdentifier]
        // Why: debug builds buy from RevenueCat's Test Store, which stands in for this app's own store.
        val store = if (entitlement.store == Store.TEST_STORE) {
            appSubscriptionCatalog.store
        } else {
            entitlement.store.toPurchaseStore()
        }
        val managementUrl = managementUrlMapper.map(
            store = store,
            subscriptionUrl = subscription?.managementUrlString,
            customerUrl = customerInfo.managementUrlString,
        )
        return storeSubscriptionMapper.map(
            StoreSubscription(
                productIdentifier = entitlement.productIdentifier,
                isActive = entitlement.isActive,
                willRenew = entitlement.willRenew,
                purchaseTimestamp = entitlement.latestPurchaseDateMillis,
                expirationTimestamp = entitlement.expirationDateMillis,
                gracePeriodEndTimestamp = subscription?.gracePeriodExpiresDateMillis,
                unsubscribeTimestamp = entitlement.unsubscribeDetectedAtMillis,
                billingIssueTimestamp = entitlement.billingIssueDetectedAtMillis,
                store = store,
                managementUrl = managementUrl,
            ),
        )
    }
}
