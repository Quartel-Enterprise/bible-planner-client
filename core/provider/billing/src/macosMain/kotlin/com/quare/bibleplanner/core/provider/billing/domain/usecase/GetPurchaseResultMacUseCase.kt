package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

internal class GetPurchaseResultMacUseCase(
    private val macStoreBilling: MacStoreBilling,
    private val errorMapper: MacStoreErrorMapper,
) : GetPurchaseResultUseCase {
    override suspend fun invoke(storePackage: StorePackage): Result<Unit> {
        val error = macStoreBilling.getPurchaseError(storePackage.identifier)
        return if (error != null) {
            Result.failure(errorMapper.map(error))
        } else {
            Result.success(Unit)
        }
    }
}
