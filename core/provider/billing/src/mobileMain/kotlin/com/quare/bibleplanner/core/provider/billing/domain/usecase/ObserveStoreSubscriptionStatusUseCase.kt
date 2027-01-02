package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.source.BillingCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.toPurchaseStore
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.Store
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ObserveStoreSubscriptionStatusUseCase(
    private val customerInfoSource: BillingCustomerInfoSource,
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val managementUrlMapper: ManagementUrlMapper,
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
    private val failedPaymentMapper: FailedPaymentMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : ObserveStoreSubscriptionStatus {
    override fun invoke(): Flow<SubscriptionStatus> = customerInfoSource.customerInfo.map { it.toSubscriptionStatus() }

    private fun CustomerInfo.toSubscriptionStatus(): SubscriptionStatus {
        // Why: an entitlement that ended stays in RevenueCat's answer, with the failed payment that ended it.
        val entitlement = entitlements.all[PRO_ENTITLEMENT_ID] ?: return SubscriptionStatus.Free
        val subscription = subscriptionsByProductIdentifier[entitlement.productIdentifier]
        // Why: debug builds buy from RevenueCat's Test Store, which stands in for this app's own store.
        val store = if (entitlement.store == Store.TEST_STORE) {
            appSubscriptionCatalog.store
        } else {
            entitlement.store.toPurchaseStore()
        }
        val managementUrl = managementUrlMapper.map(
            store = store,
            subscriptionUrl = subscription?.managementUrlString,
            customerUrl = managementUrlString,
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
