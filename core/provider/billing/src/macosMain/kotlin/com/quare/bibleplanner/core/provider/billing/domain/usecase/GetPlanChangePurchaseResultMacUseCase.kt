package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper

// Why: the App Store moves a subscription within its group by itself, so the Mac only buys the other plan.
internal class GetPlanChangePurchaseResultMacUseCase(
    private val getPurchaseResult: GetPurchaseResultUseCase,
    private val macStoreBilling: MacStoreBilling,
    private val subscriptionStatusMapper: MacStoreSubscriptionStatusMapper,
    private val proPlanTypeMapper: ProPlanTypeMapper,
) : GetPlanChangePurchaseResultUseCase {
    override suspend fun invoke(
        storePackage: StorePackage,
        oldProductIdentifier: String,
    ): Result<ProPlanType?> = getPurchaseResult(storePackage).map {
        macStoreBilling
            .getCustomerInfo(MacStoreFetchPolicy.FETCH_CURRENT)
            ?.let(subscriptionStatusMapper::proEntitlementOrNull)
            ?.productIdentifier
            ?.let(proPlanTypeMapper::map)
    }
}
