package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.ProProductIds
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal actual fun createAppSubscriptionCatalog(): AppSubscriptionCatalog = ProductSetCatalog(
    store = PurchaseStore.PLAY_STORE,
    productIdentifiers = setOf(
        ProProductIds.PLAY_MONTHLY,
        ProProductIds.PLAY_ANNUAL,
        ProProductIds.TEST_MONTHLY,
        ProProductIds.TEST_ANNUAL,
    ),
)
