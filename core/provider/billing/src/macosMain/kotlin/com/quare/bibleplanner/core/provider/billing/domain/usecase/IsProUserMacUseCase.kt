package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy

internal class IsProUserMacUseCase(
    private val macStoreBilling: MacStoreBilling,
    private val subscriptionStatusMapper: MacStoreSubscriptionStatusMapper,
) : IsProUserUseCase {
    override suspend fun invoke(): Boolean = macStoreBilling
        .getCustomerInfo(MacStoreFetchPolicy.NOT_STALE_CACHED_OR_CURRENT)
        ?.let(subscriptionStatusMapper::proEntitlementOrNull) != null
}
