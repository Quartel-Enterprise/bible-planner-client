package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createEntitlement
import com.quare.bibleplanner.core.provider.billing.data.storekit.createProCustomerInfo
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsProUserMacUseCaseTest {
    private lateinit var macStoreBilling: FakeMacStoreBilling
    private lateinit var useCase: IsProUserMacUseCase

    @Test
    fun `GIVEN a customer with Pro active WHEN asking THEN returns true`() = runTest {
        // Given
        prepareScenario(customerInfo = createProCustomerInfo())

        // When
        val isPro = useCase()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN a customer with Pro bought on the web WHEN asking THEN returns true`() = runTest {
        // Given
        prepareScenario(customerInfo = createProCustomerInfo(store = PurchaseStore.WEB))

        // When
        val isPro = useCase()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN a customer with only another entitlement WHEN asking THEN returns false`() = runTest {
        // Given
        prepareScenario(
            customerInfo = createCustomerInfo(
                entitlements = listOf(createEntitlement(identifier = "Some Other Entitlement")),
            ),
        )

        // When
        val isPro = useCase()

        // Then
        assertFalse(isPro)
    }

    @Test
    fun `GIVEN offline with nothing cached WHEN asking THEN returns false`() = runTest {
        // Given
        prepareScenario(customerInfo = null)

        // When
        val isPro = useCase()

        // Then
        assertFalse(isPro)
    }

    @Test
    fun `GIVEN a customer WHEN asking THEN asks for a not stale cached or current customer`() = runTest {
        // Given
        prepareScenario(customerInfo = createProCustomerInfo())

        // When
        useCase()

        // Then
        assertEquals(
            expected = listOf(MacStoreFetchPolicy.NOT_STALE_CACHED_OR_CURRENT),
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    private fun prepareScenario(customerInfo: MacStoreCustomerInfo?) {
        macStoreBilling = FakeMacStoreBilling()
        // Why: any other policy returns no customer, so a wrong one reads as not Pro.
        macStoreBilling.customerInfoByPolicy = mapOf(MacStoreFetchPolicy.NOT_STALE_CACHED_OR_CURRENT to customerInfo)
        useCase = IsProUserMacUseCase(
            macStoreBilling = macStoreBilling,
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
