package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.source.MacStoreCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.data.storekit.TEST_MONTHLY_PRODUCT_ID
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createProCustomerInfo
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveStoreSubscriptionStatusMacUseCaseTest {
    private lateinit var useCase: ObserveStoreSubscriptionStatusMacUseCase

    @Test
    fun `GIVEN a cached free customer and a current Pro one WHEN observing THEN emits Free then Pro`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = createCustomerInfo(),
            fetchCurrent = createProCustomerInfo(store = PurchaseStore.APP_STORE),
        )

        // When
        val statuses = useCase().take(2).toList()

        // Then
        assertEquals(
            expected = listOf(
                SubscriptionStatus.Free,
                SubscriptionStatus.Pro(
                    planType = ProPlanType.MONTHLY,
                    productIdentifier = TEST_MONTHLY_PRODUCT_ID,
                    purchaseTimestamp = null,
                    expirationTimestamp = null,
                    willRenew = true,
                    store = PurchaseStore.APP_STORE,
                    managementUrl = null,
                    failedPayment = null,
                ),
            ),
            actual = statuses,
        )
    }

    @Test
    fun `GIVEN a cached Pro customer and a current free one WHEN observing THEN emits Pro then Free`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = createProCustomerInfo(store = PurchaseStore.PLAY_STORE),
            fetchCurrent = createCustomerInfo(),
        )

        // When
        val statuses = useCase().take(2).toList()

        // Then
        assertEquals(
            expected = listOf(true, false),
            actual = statuses.map { status -> status is SubscriptionStatus.Pro },
        )
    }

    private fun prepareScenario(
        cachedOrFetched: MacStoreCustomerInfo?,
        fetchCurrent: MacStoreCustomerInfo?,
    ) {
        val macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.customerInfoByPolicy = mapOf(
            MacStoreFetchPolicy.CACHED_OR_FETCHED to cachedOrFetched,
            MacStoreFetchPolicy.FETCH_CURRENT to fetchCurrent,
        )
        val subscriptionStatusMapper = MacStoreSubscriptionStatusMapper(
            managementUrlMapper = ManagementUrlMapper(),
            storeSubscriptionMapper = StoreSubscriptionMapper(
                proPlanTypeMapper = ProPlanTypeMapper(),
                failedPaymentMapper = FailedPaymentMapper(),
                currentTimestampProvider = { 0L },
            ),
        )
        useCase = ObserveStoreSubscriptionStatusMacUseCase(
            customerInfoSource = MacStoreCustomerInfoSource(
                macStoreBilling = macStoreBilling,
                keepFailedPaymentCurrent = KeepFailedPaymentCurrentUseCase(AppForegroundStateHolder()),
                subscriptionStatusMapper = subscriptionStatusMapper,
            ),
            subscriptionStatusMapper = subscriptionStatusMapper,
        )
    }
}
