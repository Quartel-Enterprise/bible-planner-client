package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

// Why: the App Store moves a subscription within its group by itself, so the Mac only buys the other plan.
internal class GetPlanChangePurchaseResultMacUseCase(
    private val getPurchaseResult: GetPurchaseResultUseCase,
) : GetPlanChangePurchaseResultUseCase {
    override suspend fun invoke(
        storePackage: StorePackage,
        oldProductIdentifier: String,
    ): Result<Unit> = getPurchaseResult(storePackage)
}
