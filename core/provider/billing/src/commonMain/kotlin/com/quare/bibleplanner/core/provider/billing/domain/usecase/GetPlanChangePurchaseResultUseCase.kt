package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

// Why: buying the other plan of the subscription is how a store changes it; Google Play also needs the plan it replaces.
fun interface GetPlanChangePurchaseResultUseCase {
    suspend operator fun invoke(
        storePackage: StorePackage,
        oldProductIdentifier: String,
    ): Result<Unit>
}
