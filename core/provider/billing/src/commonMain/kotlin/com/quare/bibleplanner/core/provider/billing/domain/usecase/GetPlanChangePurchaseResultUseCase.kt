package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

/*
 * Why: buying the other plan of the subscription is how a store changes it; Google Play also needs the plan it
 * replaces. It returns the plan the store reports right after the purchase (null when it reports none), which tells a
 * change the App Store applied at once from one it keeps for the renewal.
 */
fun interface GetPlanChangePurchaseResultUseCase {
    suspend operator fun invoke(
        storePackage: StorePackage,
        oldProductIdentifier: String,
    ): Result<ProPlanType?>
}
