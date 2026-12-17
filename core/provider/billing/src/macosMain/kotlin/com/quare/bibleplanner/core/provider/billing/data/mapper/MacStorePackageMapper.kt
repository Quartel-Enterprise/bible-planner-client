package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage

internal class MacStorePackageMapper {
    fun map(macStorePackage: MacStorePackage): StorePackage = StorePackage(
        identifier = macStorePackage.identifier,
        priceString = macStorePackage.priceString,
        priceMicros = macStorePackage.priceMicros,
        title = macStorePackage.title,
        description = "",
        type = macStorePackage.type,
        originalObject = macStorePackage,
    )
}
