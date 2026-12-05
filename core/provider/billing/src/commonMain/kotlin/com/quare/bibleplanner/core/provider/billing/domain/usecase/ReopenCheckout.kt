package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

/*
 * Why: a purchase paid in a browser tab (the Mac and the web) waits for that tab, which can be closed or lost; this
 * opens the same checkout again without starting a second purchase. A store's own purchase sheet has nothing to
 * open again, so it does nothing there.
 */
fun interface ReopenCheckout {
    suspend operator fun invoke(storePackage: StorePackage): Result<Unit>
}
