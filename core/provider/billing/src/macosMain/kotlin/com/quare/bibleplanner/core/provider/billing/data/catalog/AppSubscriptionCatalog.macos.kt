package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.ProProductIds
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal fun createMacSubscriptionCatalog(): AppSubscriptionCatalog = ProductSetCatalog(
    store = PurchaseStore.APP_STORE,
    productIdentifiers = setOf(
        ProProductIds.MAC_MONTHLY,
        ProProductIds.MAC_ANNUAL,
        ProProductIds.TEST_MONTHLY,
        ProProductIds.TEST_ANNUAL,
    ),
)
