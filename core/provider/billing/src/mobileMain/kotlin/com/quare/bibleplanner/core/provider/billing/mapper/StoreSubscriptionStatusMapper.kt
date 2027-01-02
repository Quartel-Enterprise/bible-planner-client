package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.Store
import kotlinx.coroutines.flow.map

internal class StoreSubscriptionStatusMapper(
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val managementUrlMapper: ManagementUrlMapper,
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
    private val failedPaymentMapper: FailedPaymentMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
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
        val failedPayment = failedPaymentMapper.mapOrNull(
            billingIssueTimestamp = entitlement.billingIssueDetectedAtMillis,
            expirationTimestamp = entitlement.expirationDateMillis,
            gracePeriodEndTimestamp = subscription?.gracePeriodExpiresDateMillis,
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
                store = store,
                managementUrl = managementUrl,
                failedPayment = failedPayment,
            )
        } else {
            failedPaymentMapper.mapEnded(
                failedPayment = failedPayment,
                productIdentifier = entitlement.productIdentifier,
                store = store,
                managementUrl = managementUrl,
                nowTimestamp = currentTimestampProvider.getCurrentTimestamp(),
            )
        }
    }
}
