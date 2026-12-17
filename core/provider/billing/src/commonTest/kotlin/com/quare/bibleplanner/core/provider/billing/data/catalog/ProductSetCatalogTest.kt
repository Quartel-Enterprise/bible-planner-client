package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ProductSetCatalogTest {
    private lateinit var catalog: ProductSetCatalog

    @Test
    fun `GIVEN a catalog of the iPhone products WHEN asking about a listed product THEN sells it`() {
        // When
        val sells = catalog.isSold(IPHONE_ANNUAL)

        // Then
        assertTrue(sells)
    }

    @Test
    fun `GIVEN the iPhone products WHEN asking about a Mac product of the same store THEN does not sell it`() {
        // When
        val sells = catalog.isSold(MAC_MONTHLY)

        // Then
        assertFalse(sells)
    }

    @Test
    fun `GIVEN a catalog of the iPhone products WHEN reading its store THEN exposes the App Store`() {
        // When
        val store = catalog.store

        // Then
        assertEquals(
            expected = PurchaseStore.APP_STORE,
            actual = store,
        )
    }

    @BeforeTest
    fun setUp() {
        catalog = ProductSetCatalog(
            store = PurchaseStore.APP_STORE,
            productIdentifiers = setOf(IPHONE_MONTHLY, IPHONE_ANNUAL),
        )
    }

    private companion object {
        const val IPHONE_MONTHLY = "com.quare.bibleplanner.premium.monthly"
        const val IPHONE_ANNUAL = "com.quare.bibleplanner.premium.annual"
        const val MAC_MONTHLY = "com.quare.bibleplanner.macos.premium.monthly"
    }
}
