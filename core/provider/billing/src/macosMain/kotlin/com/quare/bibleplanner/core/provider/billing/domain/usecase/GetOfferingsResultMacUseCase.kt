package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStorePackageMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

internal class GetOfferingsResultMacUseCase(
    private val macStoreBilling: MacStoreBilling,
    private val packageMapper: MacStorePackageMapper,
    private val errorMapper: MacStoreErrorMapper,
) : GetOfferingsResultUseCase {
    override suspend fun invoke(): Result<List<StorePackage>> {
        val offerings = macStoreBilling.getOfferings()
        val error = offerings.error
        return if (error != null) {
            Result.failure(errorMapper.map(error))
        } else {
            Result.success(offerings.packages.map(packageMapper::map))
        }
    }
}
