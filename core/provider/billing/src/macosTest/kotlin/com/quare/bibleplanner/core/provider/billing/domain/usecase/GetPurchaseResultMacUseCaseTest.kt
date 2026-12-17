package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreError
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreErrorCode
import com.quare.bibleplanner.core.provider.billing.data.storekit.createError
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class GetPurchaseResultMacUseCaseTest {
    private val storePackage = StorePackage(
        identifier = "\$rc_annual",
        priceString = "$59.99",
        priceMicros = 59_990_000,
        title = "Annual",
        description = "",
        type = StorePackageType.ANNUAL,
        originalObject = null,
    )

    private lateinit var macStoreBilling: FakeMacStoreBilling
    private lateinit var useCase: GetPurchaseResultMacUseCase

    @Test
    fun `GIVEN a package WHEN purchasing THEN buys it by its identifier`() = runTest {
        // Given
        prepareScenario(purchaseError = null)

        // When
        useCase(storePackage)

        // Then
        assertEquals(
            expected = listOf("\$rc_annual"),
            actual = macStoreBilling.purchasedPackageIdentifiers,
        )
    }

    @Test
    fun `GIVEN the store takes the payment WHEN purchasing THEN succeeds`() = runTest {
        // Given
        prepareScenario(purchaseError = null)

        // When
        val result = useCase(storePackage)

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN the user cancels the purchase WHEN purchasing THEN fails with UserCancelled`() = runTest {
        // Given
        prepareScenario(purchaseError = createError(code = MacStoreErrorCode.PURCHASE_CANCELLED))

        // When
        val result = useCase(storePackage)

        // Then
        assertIs<BillingException.UserCancelled>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a purchase waiting for Ask to Buy WHEN purchasing THEN fails with PaymentPending`() = runTest {
        // Given
        prepareScenario(purchaseError = createError(code = MacStoreErrorCode.PAYMENT_PENDING))

        // When
        val result = useCase(storePackage)

        // Then
        assertIs<BillingException.PaymentPending>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN no connection WHEN purchasing THEN fails with NetworkError`() = runTest {
        // Given
        prepareScenario(purchaseError = createError(code = MacStoreErrorCode.NETWORK))

        // When
        val result = useCase(storePackage)

        // Then
        assertIs<BillingException.NetworkError>(result.exceptionOrNull())
    }

    private fun prepareScenario(purchaseError: MacStoreError?) {
        macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.purchaseError = purchaseError
        useCase = GetPurchaseResultMacUseCase(
            macStoreBilling = macStoreBilling,
            errorMapper = MacStoreErrorMapper(),
        )
    }
}
