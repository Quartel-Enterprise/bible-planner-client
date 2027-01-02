package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreEntitlement
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.StoreSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper

internal class MacStoreSubscriptionStatusMapper(
    private val managementUrlMapper: ManagementUrlMapper,
    private val storeSubscriptionMapper: StoreSubscriptionMapper,
) {
    fun map(customerInfo: MacStoreCustomerInfo): SubscriptionStatus {
        val entitlement = customerInfo.entitlements.firstOrNull(::isPro) ?: return SubscriptionStatus.Free
        val managementUrl = managementUrlMapper.map(
            store = entitlement.store,
            subscriptionUrl = customerInfo.subscriptionManagementUrls[entitlement.productIdentifier],
            customerUrl = customerInfo.managementUrl,
        )
        return storeSubscriptionMapper.map(
            StoreSubscription(
                productIdentifier = entitlement.productIdentifier,
                isActive = entitlement.isActive,
                willRenew = entitlement.willRenew,
                purchaseTimestamp = entitlement.latestPurchaseDateMillis,
                expirationTimestamp = entitlement.expirationDateMillis,
                gracePeriodEndTimestamp = customerInfo.gracePeriodEndsMillis[entitlement.productIdentifier],
                unsubscribeTimestamp = entitlement.unsubscribeDetectedAtMillis,
                billingIssueTimestamp = entitlement.billingIssueDetectedAtMillis,
                store = entitlement.store,
                managementUrl = managementUrl,
            ),
        )
    }

    fun proEntitlementOrNull(customerInfo: MacStoreCustomerInfo): MacStoreEntitlement? =
        customerInfo.entitlements.firstOrNull { entitlement -> isPro(entitlement) && entitlement.isActive }

    private fun isPro(entitlement: MacStoreEntitlement): Boolean = entitlement.identifier == PRO_ENTITLEMENT_ID
}
