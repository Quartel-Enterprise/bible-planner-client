package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.dto.EntitlementDto
import com.quare.bibleplanner.core.provider.billing.data.dto.SubscriberResponseDto
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID

internal class ProEntitlementMapper(
    private val epochMillisMapper: EpochMillisMapper,
) {
    // Why: RevenueCat keeps the entitlement of a subscription that ended.
    fun mapEntitlement(response: SubscriberResponseDto): EntitlementDto? = response.subscriber
        .entitlements[PRO_ENTITLEMENT_ID]

    fun mapWillRenew(
        response: SubscriberResponseDto,
        productIdentifier: String,
    ): Boolean = response.subscriber
        .subscriptions[productIdentifier]
        ?.unsubscribeDetectedAt == null

    fun isActive(
        entitlement: EntitlementDto,
        nowMillis: Long,
    ): Boolean {
        val expirationDates = listOfNotNull(entitlement.expiresDate, entitlement.gracePeriodExpiresDate)
        if (expirationDates.isEmpty()) return true
        val expirationMillis = expirationDates
            .mapNotNull(epochMillisMapper::map)
            .maxOrNull()
            ?: return false
        return expirationMillis > nowMillis
    }
}
