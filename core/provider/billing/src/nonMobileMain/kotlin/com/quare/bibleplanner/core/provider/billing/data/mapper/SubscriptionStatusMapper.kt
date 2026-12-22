package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.dto.SubscriberResponseDto
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper

internal class SubscriptionStatusMapper(
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val proEntitlementMapper: ProEntitlementMapper,
    private val epochMillisMapper: EpochMillisMapper,
    private val purchaseStoreMapper: PurchaseStoreMapper,
    private val managementUrlMapper: ManagementUrlMapper,
) {
    fun map(response: SubscriberResponseDto?): SubscriptionStatus {
        val entitlement = response
            ?.let(proEntitlementMapper::mapActiveEntitlement)
            ?: return SubscriptionStatus.Free
        val subscription = response.subscriber.subscriptions[entitlement.productIdentifier]
        val store = purchaseStoreMapper.map(subscription?.store)
        return SubscriptionStatus.Pro(
            planType = proPlanTypeMapper.map(entitlement.productIdentifier),
            productIdentifier = entitlement.productIdentifier,
            purchaseTimestamp = entitlement.purchaseDate?.let(epochMillisMapper::map),
            expirationTimestamp = entitlement.expiresDate?.let(epochMillisMapper::map),
            willRenew = proEntitlementMapper.mapWillRenew(
                response = response,
                productIdentifier = entitlement.productIdentifier,
            ),
            store = store,
            managementUrl = managementUrlMapper.map(
                store = store,
                subscriptionUrl = subscription?.managementUrl,
                customerUrl = response.subscriber.managementUrl,
            ),
        )
    }
}
