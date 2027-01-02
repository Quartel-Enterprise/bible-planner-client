package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreErrorCode
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreRestoreResult
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createEntitlement
import com.quare.bibleplanner.core.provider.billing.data.storekit.createError
import com.quare.bibleplanner.core.provider.billing.data.storekit.createProCustomerInfo
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class GetRestorePurchaseResultMacUseCaseTest {
    private lateinit var useCase: GetRestorePurchaseResultMacUseCase

    @Test
    fun `GIVEN a restored customer with Pro active WHEN restoring THEN succeeds`() = runTest {
        // Given
        prepareScenario(
            restoreResult = MacStoreRestoreResult(
                customerInfo = createProCustomerInfo(),
                error = null,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN a restored customer with Pro bought on the Play Store WHEN restoring THEN succeeds`() = runTest {
        // Given
        prepareScenario(
            restoreResult = MacStoreRestoreResult(
                customerInfo = createProCustomerInfo(store = PurchaseStore.PLAY_STORE),
                error = null,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN a restored customer without active entitlements WHEN restoring THEN fails with RestorePurchaseFailed`() =
        runTest {
            // Given
            prepareScenario(
                restoreResult = MacStoreRestoreResult(
                    customerInfo = createCustomerInfo(),
                    error = null,
                ),
            )

            // When
            val result = useCase()

            // Then
            assertIs<BillingException.RestorePurchaseFailed>(result.exceptionOrNull())
        }

    @Test
    fun `GIVEN a restored customer with another entitlement WHEN restoring THEN fails with RestorePurchaseFailed`() =
        runTest {
            // Given
            prepareScenario(
                restoreResult = MacStoreRestoreResult(
                    customerInfo = createCustomerInfo(
                        entitlements = listOf(createEntitlement(identifier = "Some Other Entitlement")),
                    ),
                    error = null,
                ),
            )

            // When
            val result = useCase()

            // Then
            assertIs<BillingException.RestorePurchaseFailed>(result.exceptionOrNull())
        }

    @Test
    fun `GIVEN a restore without customer nor error WHEN restoring THEN fails with RestorePurchaseFailed`() = runTest {
        // Given
        prepareScenario(
            restoreResult = MacStoreRestoreResult(
                customerInfo = null,
                error = null,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertIs<BillingException.RestorePurchaseFailed>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a restore that fails offline WHEN restoring THEN fails with NetworkError`() = runTest {
        // Given
        prepareScenario(
            restoreResult = MacStoreRestoreResult(
                customerInfo = null,
                error = createError(code = MacStoreErrorCode.NETWORK),
            ),
        )

        // When
        val result = useCase()

        // Then
        assertIs<BillingException.NetworkError>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a restore error next to a Pro customer WHEN restoring THEN fails with the mapped error`() = runTest {
        // Given
        prepareScenario(
            restoreResult = MacStoreRestoreResult(
                customerInfo = createProCustomerInfo(),
                error = createError(
                    code = MacStoreErrorCode.OTHER,
                    message = "Receipt invalid",
                ),
            ),
        )

        // When
        val result = useCase()

        // Then
        assertIs<BillingException.Unknown>(result.exceptionOrNull())
    }

    private fun prepareScenario(restoreResult: MacStoreRestoreResult) {
        val macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.restoreResult = restoreResult
        useCase = GetRestorePurchaseResultMacUseCase(
            macStoreBilling = macStoreBilling,
            errorMapper = MacStoreErrorMapper(),
            subscriptionStatusMapper = MacStoreSubscriptionStatusMapper(
                managementUrlMapper = ManagementUrlMapper(),
                storeSubscriptionMapper = StoreSubscriptionMapper(
                    proPlanTypeMapper = ProPlanTypeMapper(),
                    failedPaymentMapper = FailedPaymentMapper(),
                    currentTimestampProvider = { 0L },
                ),
            ),
        )
    }
}
