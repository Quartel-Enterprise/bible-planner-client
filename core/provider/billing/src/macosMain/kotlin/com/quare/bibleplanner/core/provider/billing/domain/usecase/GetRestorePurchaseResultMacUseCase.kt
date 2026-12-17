package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException

// Why: a restore that finds no Pro subscription fails, so the paywall says so instead of celebrating.
internal class GetRestorePurchaseResultMacUseCase(
    private val macStoreBilling: MacStoreBilling,
    private val errorMapper: MacStoreErrorMapper,
    private val subscriptionStatusMapper: MacStoreSubscriptionStatusMapper,
) : GetRestorePurchaseResultUseCase {
    override suspend fun invoke(): Result<Unit> {
        val result = macStoreBilling.restorePurchases()
        val error = result.error
        val customerInfo = result.customerInfo
        return when {
            error != null -> Result.failure(errorMapper.map(error))

            customerInfo != null && subscriptionStatusMapper.proEntitlementOrNull(
                customerInfo,
            ) != null -> Result.success(Unit)

            else -> Result.failure(BillingException.RestorePurchaseFailed())
        }
    }
}
