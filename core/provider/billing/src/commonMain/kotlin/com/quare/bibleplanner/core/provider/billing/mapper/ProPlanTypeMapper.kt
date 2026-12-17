package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.ProProductIds

internal class ProPlanTypeMapper {
    fun map(productIdentifier: String): ProPlanType = when (productIdentifier) {
        ProProductIds.APPLE_MONTHLY,
        ProProductIds.MAC_MONTHLY,
        ProProductIds.PLAY_MONTHLY,
        ProProductIds.WEB_MONTHLY,
        ProProductIds.LEGACY_WEB_MONTHLY,
        ProProductIds.TEST_MONTHLY,
        -> ProPlanType.MONTHLY

        ProProductIds.APPLE_ANNUAL,
        ProProductIds.MAC_ANNUAL,
        ProProductIds.PLAY_ANNUAL,
        ProProductIds.WEB_ANNUAL,
        ProProductIds.LEGACY_WEB_ANNUAL,
        ProProductIds.TEST_ANNUAL,
        -> ProPlanType.ANNUAL

        else -> ProPlanType.UNKNOWN
    }
}
