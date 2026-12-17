package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.ProProductIds
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal fun createWebSubscriptionCatalog(): AppSubscriptionCatalog = ProductSetCatalog(
    store = PurchaseStore.WEB,
    productIdentifiers = setOf(
        ProProductIds.WEB_MONTHLY,
        ProProductIds.WEB_ANNUAL,
        ProProductIds.LEGACY_WEB_MONTHLY,
        ProProductIds.LEGACY_WEB_ANNUAL,
    ),
)
