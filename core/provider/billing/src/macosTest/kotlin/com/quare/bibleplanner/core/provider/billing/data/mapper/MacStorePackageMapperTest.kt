package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MacStorePackageMapperTest {
    private val mapper = MacStorePackageMapper()

    @Test
    fun `GIVEN a store package WHEN mapping THEN keeps its identifier prices title and type`() {
        // Given
        val macStorePackage = MacStorePackage(
            identifier = "\$rc_annual",
            type = StorePackageType.ANNUAL,
            priceString = "R\$ 99,90",
            priceMicros = 99_900_000,
            title = "Bible Planner Pro Annual",
        )

        // When
        val storePackage = mapper.map(macStorePackage)

        // Then
        assertEquals(
            expected = listOf<Any>(
                "\$rc_annual",
                "R\$ 99,90",
                99_900_000L,
                "Bible Planner Pro Annual",
                StorePackageType.ANNUAL,
            ),
            actual = listOf(
                storePackage.identifier,
                storePackage.priceString,
                storePackage.priceMicros,
                storePackage.title,
                storePackage.type,
            ),
        )
    }

    @Test
    fun `GIVEN a store package WHEN mapping THEN leaves the description empty`() {
        // Given
        val macStorePackage = MacStorePackage(
            identifier = "\$rc_monthly",
            type = StorePackageType.MONTHLY,
            priceString = "$9.99",
            priceMicros = 9_990_000,
            title = "Bible Planner Pro Monthly",
        )

        // When
        val storePackage = mapper.map(macStorePackage)

        // Then
        assertEquals(
            expected = "",
            actual = storePackage.description,
        )
    }
}
