package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStorePackageMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreErrorCode
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreOfferings
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStorePackage
import com.quare.bibleplanner.core.provider.billing.data.storekit.createError
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class GetOfferingsResultMacUseCaseTest {
    private val monthly = MacStorePackage(
        identifier = "\$rc_monthly",
        type = StorePackageType.MONTHLY,
        priceString = "$9.99",
        priceMicros = 9_990_000,
        title = "Monthly",
    )
    private val annual = MacStorePackage(
        identifier = "\$rc_annual",
        type = StorePackageType.ANNUAL,
        priceString = "$59.99",
        priceMicros = 59_990_000,
        title = "Annual",
    )

    private lateinit var useCase: GetOfferingsResultMacUseCase

    @Test
    fun `GIVEN an offering with packages WHEN getting offerings THEN succeeds with the mapped packages`() = runTest {
        // Given
        prepareScenario(
            offerings = MacStoreOfferings(
                packages = listOf(monthly, annual),
                error = null,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertEquals(
            expected = listOf(
                "\$rc_monthly" to StorePackageType.MONTHLY,
                "\$rc_annual" to StorePackageType.ANNUAL,
            ),
            actual = result.getOrThrow().map { storePackage -> storePackage.identifier to storePackage.type },
        )
    }

    @Test
    fun `GIVEN an empty offering WHEN getting offerings THEN succeeds with an empty list`() = runTest {
        // Given
        prepareScenario(
            offerings = MacStoreOfferings(
                packages = emptyList(),
                error = null,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = result.getOrThrow(),
        )
    }

    @Test
    fun `GIVEN offerings that failed offline WHEN getting offerings THEN fails with NetworkError`() = runTest {
        // Given
        prepareScenario(
            offerings = MacStoreOfferings(
                packages = emptyList(),
                error = createError(code = MacStoreErrorCode.NETWORK),
            ),
        )

        // When
        val result = useCase()

        // Then
        assertIs<BillingException.NetworkError>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN offerings that failed otherwise WHEN getting offerings THEN fails with Unknown carrying the message`() =
        runTest {
            // Given
            prepareScenario(
                offerings = MacStoreOfferings(
                    packages = emptyList(),
                    error = createError(
                        code = MacStoreErrorCode.OTHER,
                        message = "No current offering",
                    ),
                ),
            )

            // When
            val result = useCase()

            // Then
            assertEquals(
                expected = BillingException.Unknown("No current offering"),
                actual = result.exceptionOrNull(),
            )
        }

    @Test
    fun `GIVEN offerings with packages and an error WHEN getting offerings THEN fails with the mapped error`() =
        runTest {
            // Given
            prepareScenario(
                offerings = MacStoreOfferings(
                    packages = listOf(monthly),
                    error = createError(code = MacStoreErrorCode.NETWORK),
                ),
            )

            // When
            val result = useCase()

            // Then
            assertIs<BillingException.NetworkError>(result.exceptionOrNull())
        }

    private fun prepareScenario(offerings: MacStoreOfferings) {
        val macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.offerings = offerings
        useCase = GetOfferingsResultMacUseCase(
            macStoreBilling = macStoreBilling,
            packageMapper = MacStorePackageMapper(),
            errorMapper = MacStoreErrorMapper(),
        )
    }
}
