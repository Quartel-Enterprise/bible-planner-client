package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreEntitlement
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper

internal class MacStoreSubscriptionStatusMapper(
    private val localDateTimeProvider: LocalDateTimeProvider,
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val managementUrlMapper: ManagementUrlMapper,
) {
    fun map(customerInfo: MacStoreCustomerInfo): SubscriptionStatus {
        val entitlement = proEntitlementOrNull(customerInfo) ?: return SubscriptionStatus.Free
        return SubscriptionStatus.Pro(
            planType = proPlanTypeMapper.map(entitlement.productIdentifier),
            productIdentifier = entitlement.productIdentifier,
            purchaseDate = entitlement.latestPurchaseDateMillis?.let(localDateTimeProvider::getLocalDateTime),
            expirationDate = entitlement.expirationDateMillis?.let(localDateTimeProvider::getLocalDateTime),
            willRenew = entitlement.willRenew,
            store = entitlement.store,
            managementUrl = managementUrlMapper.map(
                store = entitlement.store,
                subscriptionUrl = customerInfo.subscriptionManagementUrls[entitlement.productIdentifier],
                customerUrl = customerInfo.managementUrl,
            ),
        )
    }

    fun proEntitlementOrNull(customerInfo: MacStoreCustomerInfo): MacStoreEntitlement? =
        customerInfo.activeEntitlements.firstOrNull { entitlement -> entitlement.identifier == PRO_ENTITLEMENT_ID }
}
