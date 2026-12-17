package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal class ProductSetCatalog(
    override val store: PurchaseStore,
    private val productIdentifiers: Set<String>,
) : AppSubscriptionCatalog {
    override fun isSold(productIdentifier: String): Boolean = productIdentifier in productIdentifiers
}
