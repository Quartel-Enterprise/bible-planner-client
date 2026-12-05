package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class GetPurchaseResultDesktopUseCase(
    private val openBrowserCheckout: OpenBrowserCheckoutUseCase,
    private val awaitProEntitlement: AwaitProEntitlementUseCase,
) : GetPurchaseResultUseCase {
    override suspend fun invoke(storePackage: StorePackage): Result<Unit> = suspendRunCatching {
        openBrowserCheckout(storePackage).getOrThrow()
        if (!awaitProEntitlement()) throw BillingException.BrowserCheckoutNotConfirmed()
    }
}
