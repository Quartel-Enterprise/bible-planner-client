package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.billing.domain.model.StoreSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus

// Why: shared by the mobile apps and the Mac, whose SDKs differ only in their types.
internal class StoreSubscriptionMapper(
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val failedPaymentMapper: FailedPaymentMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    fun map(subscription: StoreSubscription): SubscriptionStatus {
        val failedPayment = failedPaymentMapper.mapOrNull(
            billingIssueTimestamp = subscription.billingIssueTimestamp,
            unsubscribeTimestamp = subscription.unsubscribeTimestamp,
            expirationTimestamp = subscription.expirationTimestamp,
            gracePeriodEndTimestamp = subscription.gracePeriodEndTimestamp,
        )
        return if (subscription.isActive) {
            SubscriptionStatus.Pro(
                planType = proPlanTypeMapper.map(subscription.productIdentifier),
                productIdentifier = subscription.productIdentifier,
                purchaseTimestamp = subscription.purchaseTimestamp,
                expirationTimestamp = subscription.expirationTimestamp,
                willRenew = failedPaymentMapper.mapWillRenew(
                    willRenew = subscription.willRenew,
                    billingIssueTimestamp = subscription.billingIssueTimestamp,
                    unsubscribeTimestamp = subscription.unsubscribeTimestamp,
                ),
                store = subscription.store,
                managementUrl = subscription.managementUrl,
                failedPayment = failedPayment,
            )
        } else {
            failedPaymentMapper.mapEnded(
                failedPayment = failedPayment,
                productIdentifier = subscription.productIdentifier,
                store = subscription.store,
                managementUrl = subscription.managementUrl,
                nowTimestamp = currentTimestampProvider.getCurrentTimestamp(),
            )
        }
    }
}
