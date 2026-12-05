package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

/*
 * Why: a purchase paid in a browser tab (the Mac and the web) waits for that tab, which can be closed or lost; this
 * opens the same checkout again, the one address the purchase link has for that account and package, so the purchase
 * already waiting is the one that gets paid. A store's own purchase sheet has nothing to open again, so it fails
 * there.
 */
fun interface ReopenCheckout {
    suspend operator fun invoke(storePackage: StorePackage): Result<Unit>
}
