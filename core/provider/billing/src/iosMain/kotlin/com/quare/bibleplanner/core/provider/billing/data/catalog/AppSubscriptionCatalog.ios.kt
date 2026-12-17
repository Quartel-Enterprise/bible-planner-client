package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.ProProductIds
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal actual fun createAppSubscriptionCatalog(): AppSubscriptionCatalog = ProductSetCatalog(
    store = PurchaseStore.APP_STORE,
    productIdentifiers = setOf(
        ProProductIds.APPLE_MONTHLY,
        ProProductIds.APPLE_ANNUAL,
        ProProductIds.TEST_MONTHLY,
        ProProductIds.TEST_ANNUAL,
    ),
)
