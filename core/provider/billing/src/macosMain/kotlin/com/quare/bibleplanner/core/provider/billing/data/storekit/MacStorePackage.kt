package com.quare.bibleplanner.core.provider.billing.data.storekit

import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType

data class MacStorePackage(
    val identifier: String,
    val type: StorePackageType,
    val priceString: String,
    val priceMicros: Long,
    val title: String,
)
