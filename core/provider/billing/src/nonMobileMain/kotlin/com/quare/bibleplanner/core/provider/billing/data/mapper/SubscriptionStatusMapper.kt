package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.dto.SubscriberResponseDto
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper

internal class SubscriptionStatusMapper(
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val proEntitlementMapper: ProEntitlementMapper,
    private val epochMillisMapper: EpochMillisMapper,
    private val purchaseStoreMapper: PurchaseStoreMapper,
    private val managementUrlMapper: ManagementUrlMapper,
    private val failedPaymentMapper: FailedPaymentMapper,
) {
    fun map(response: SubscriberResponseDto?): SubscriptionStatus {
        val entitlement = response
            ?.let(proEntitlementMapper::mapEntitlement)
            ?: return SubscriptionStatus.Free
        val subscription = response.subscriber.subscriptions[entitlement.productIdentifier]
        val store = purchaseStoreMapper.map(subscription?.store)
        val managementUrl = managementUrlMapper.map(
            store = store,
            subscriptionUrl = subscription?.managementUrl,
            customerUrl = response.subscriber.managementUrl,
        )
        val expirationTimestamp = entitlement.expiresDate?.let(epochMillisMapper::map)
        val billingIssueTimestamp = subscription?.billingIssuesDetectedAt?.let(epochMillisMapper::map)
        val unsubscribeTimestamp = subscription?.unsubscribeDetectedAt?.let(epochMillisMapper::map)
        val failedPayment = failedPaymentMapper.mapOrNull(
            billingIssueTimestamp = billingIssueTimestamp,
            unsubscribeTimestamp = unsubscribeTimestamp,
            expirationTimestamp = expirationTimestamp,
            gracePeriodEndTimestamp = entitlement.gracePeriodExpiresDate?.let(epochMillisMapper::map),
        )
        val isActive = proEntitlementMapper.isActive(
            entitlement = entitlement,
            nowMillis = response.requestDateMillis,
        )
        if (!isActive) {
            return failedPaymentMapper.mapEnded(
                failedPayment = failedPayment,
                productIdentifier = entitlement.productIdentifier,
                store = store,
                managementUrl = managementUrl,
                nowTimestamp = response.requestDateMillis,
            )
        }
        return SubscriptionStatus.Pro(
            planType = proPlanTypeMapper.map(entitlement.productIdentifier),
            productIdentifier = entitlement.productIdentifier,
            purchaseTimestamp = entitlement.purchaseDate?.let(epochMillisMapper::map),
            expirationTimestamp = expirationTimestamp,
            willRenew = failedPaymentMapper.mapWillRenew(
                willRenew = proEntitlementMapper.mapWillRenew(
                    response = response,
                    productIdentifier = entitlement.productIdentifier,
                ),
                billingIssueTimestamp = billingIssueTimestamp,
                unsubscribeTimestamp = unsubscribeTimestamp,
            ),
            store = store,
            managementUrl = managementUrl,
            failedPayment = failedPayment,
        )
    }
}
