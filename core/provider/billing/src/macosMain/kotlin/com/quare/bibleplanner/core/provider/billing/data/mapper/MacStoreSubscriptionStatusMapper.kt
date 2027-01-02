package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreEntitlement
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper

internal class MacStoreSubscriptionStatusMapper(
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val managementUrlMapper: ManagementUrlMapper,
    private val failedPaymentMapper: FailedPaymentMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    fun map(customerInfo: MacStoreCustomerInfo): SubscriptionStatus {
        val entitlement = customerInfo.entitlements.firstOrNull(::isPro) ?: return SubscriptionStatus.Free
        val managementUrl = managementUrlMapper.map(
            store = entitlement.store,
            subscriptionUrl = customerInfo.subscriptionManagementUrls[entitlement.productIdentifier],
            customerUrl = customerInfo.managementUrl,
        )
        val failedPayment = failedPaymentMapper.mapOrNull(
            billingIssueTimestamp = entitlement.billingIssueDetectedAtMillis,
            expirationTimestamp = entitlement.expirationDateMillis,
            gracePeriodEndTimestamp = customerInfo.gracePeriodEndsMillis[entitlement.productIdentifier],
        )
        return if (entitlement.isActive) {
            SubscriptionStatus.Pro(
                planType = proPlanTypeMapper.map(entitlement.productIdentifier),
                productIdentifier = entitlement.productIdentifier,
                purchaseTimestamp = entitlement.latestPurchaseDateMillis,
                expirationTimestamp = entitlement.expirationDateMillis,
                willRenew = failedPaymentMapper.mapWillRenew(
                    willRenew = entitlement.willRenew,
                    billingIssueTimestamp = entitlement.billingIssueDetectedAtMillis,
                    unsubscribeTimestamp = entitlement.unsubscribeDetectedAtMillis,
                ),
                store = entitlement.store,
                managementUrl = managementUrl,
                failedPayment = failedPayment,
            )
        } else {
            failedPaymentMapper.mapEnded(
                failedPayment = failedPayment,
                productIdentifier = entitlement.productIdentifier,
                store = entitlement.store,
                managementUrl = managementUrl,
                nowTimestamp = currentTimestampProvider.getCurrentTimestamp(),
            )
        }
    }

    fun proEntitlementOrNull(customerInfo: MacStoreCustomerInfo): MacStoreEntitlement? =
        customerInfo.entitlements.firstOrNull { entitlement -> isPro(entitlement) && entitlement.isActive }

    private fun isPro(entitlement: MacStoreEntitlement): Boolean = entitlement.identifier == PRO_ENTITLEMENT_ID
}
