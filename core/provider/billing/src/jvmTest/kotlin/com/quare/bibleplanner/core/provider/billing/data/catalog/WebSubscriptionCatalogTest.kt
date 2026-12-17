package com.quare.bibleplanner.core.provider.billing.data.catalog

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WebSubscriptionCatalogTest {
    @Test
    fun `GIVEN the website catalog WHEN reading its store THEN it is the website`() {
        // Given
        val catalog = createWebSubscriptionCatalog()

        // When
        val store = catalog.store

        // Then
        assertEquals(
            expected = PurchaseStore.WEB,
            actual = store,
        )
    }

    @Test
    fun `GIVEN the website catalog WHEN asking about its products THEN sells the current and legacy web plans only`() {
        // Given
        val catalog = createWebSubscriptionCatalog()

        // When
        val sold = listOf(
            "prod_web_2",
            "prod_web_2_yearly",
            "prod_web_1",
            "prod_web_1_yearly",
            "bibleplanner.premium:bibleplanner-premium-month",
            "com.quare.bibleplanner.premium.annual",
        ).map(catalog::isSold)

        // Then
        assertEquals(
            expected = listOf(true, true, true, true, false, false),
            actual = sold,
        )
    }
}
