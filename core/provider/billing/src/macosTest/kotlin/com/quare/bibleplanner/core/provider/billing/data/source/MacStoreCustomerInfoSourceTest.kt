package com.quare.bibleplanner.core.provider.billing.data.source

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.data.storekit.TEST_PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createEntitlement
import com.quare.bibleplanner.core.provider.billing.data.storekit.createProCustomerInfo
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class MacStoreCustomerInfoSourceTest {
    private val cached = createCustomerInfo(managementUrl = "https://example.com/cached")
    private val current = createProCustomerInfo()
    private val stopTimeoutWithMargin = 10.seconds
    private val settleDuration = 300.milliseconds
    private val failed = createFailedCustomerInfo(isActive = true)
    private val pushed = createCustomerInfo(managementUrl = "https://example.com/pushed")

    private val seedPolicies = listOf(
        MacStoreFetchPolicy.CACHED_OR_FETCHED,
        MacStoreFetchPolicy.FETCH_CURRENT,
    )

    private lateinit var macStoreBilling: FakeMacStoreBilling
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder
    private lateinit var source: MacStoreCustomerInfoSource

    @Test
    fun `GIVEN a cached and a current customer WHEN collecting THEN emits the cached one then the current one`() =
        runTest {
            // Given
            prepareScenario(
                cachedOrFetched = cached,
                fetchCurrent = current,
            )

            // When
            val emissions = source.customerInfo.take(2).toList()

            // Then
            assertEquals(
                expected = listOf(cached, current),
                actual = emissions,
            )
        }

    @Test
    fun `GIVEN a customer WHEN collecting THEN asks the cached one before the current one`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = cached,
            fetchCurrent = current,
        )

        // When
        source.customerInfo.take(2).toList()

        // Then
        assertEquals(
            expected = listOf(
                MacStoreFetchPolicy.CACHED_OR_FETCHED,
                MacStoreFetchPolicy.FETCH_CURRENT,
            ),
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    @Test
    fun `GIVEN no cached customer offline WHEN collecting THEN skips it and emits the current one`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = null,
            fetchCurrent = current,
        )

        // When
        val firstEmission = source.customerInfo.first()

        // Then
        assertEquals(
            expected = current,
            actual = firstEmission,
        )
    }

    @Test
    fun `GIVEN no customer at all offline WHEN RevenueCat pushes one THEN emits only the pushed one`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = null,
            fetchCurrent = null,
        )
        val firstEmission = async { source.customerInfo.first() }
        awaitUntil { macStoreBilling.requestedFetchPolicies.size == 2 }

        // When
        macStoreBilling.customerInfoListener?.onCustomerInfoUpdated(pushed)

        // Then
        assertEquals(
            expected = pushed,
            actual = firstEmission.await(),
        )
    }

    @Test
    fun `GIVEN the seeded customers WHEN RevenueCat pushes an update THEN emits it after them`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = cached,
            fetchCurrent = current,
        )
        val emissions = async { source.customerInfo.take(3).toList() }
        awaitUntil { macStoreBilling.requestedFetchPolicies.size == 2 }

        // When
        macStoreBilling.customerInfoListener?.onCustomerInfoUpdated(pushed)

        // Then
        assertEquals(
            expected = listOf(cached, current, pushed),
            actual = emissions.await(),
        )
    }

    @Test
    fun `GIVEN a collector WHEN it stops THEN keeps the listener during the stop timeout`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = cached,
            fetchCurrent = current,
        )

        // When
        source.customerInfo.first()

        // Then
        assertNotNull(macStoreBilling.customerInfoListener)
    }

    @Test
    fun `GIVEN a collector WHEN nobody collects past the stop timeout THEN clears the listener`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = cached,
            fetchCurrent = current,
        )
        source.customerInfo.first()

        // When
        awaitUntil(timeout = stopTimeoutWithMargin) { macStoreBilling.customerInfoListener == null }

        // Then
        assertNull(macStoreBilling.customerInfoListener)
        assertEquals(
            expected = 2,
            actual = macStoreBilling.customerInfoListenerChanges.size,
        )
    }

    @Test
    fun `GIVEN an app in the foreground WHEN the payment is failed THEN asks nothing more right away`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = failed,
            fetchCurrent = failed,
            isForeground = true,
        )

        // When
        collectInBackground()
        settle()

        // Then
        assertEquals(
            expected = seedPolicies,
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    @Test
    fun `GIVEN a failed payment WHEN the person comes back to the app THEN asks the current customer again`() =
        runTest {
            // Given
            prepareScenario(
                cachedOrFetched = failed,
                fetchCurrent = failed,
                isForeground = true,
            )
            collectInBackground()
            awaitUntil { macStoreBilling.requestedFetchPolicies.size == 2 }

            // When
            comeBackToTheApp()
            awaitUntil { macStoreBilling.requestedFetchPolicies.size == 3 }

            // Then
            assertEquals(
                expected = MacStoreFetchPolicy.FETCH_CURRENT,
                actual = macStoreBilling.requestedFetchPolicies.last(),
            )
        }

    @Test
    fun `GIVEN a payment fixed in the store WHEN the person comes back to the app THEN emits the paid customer`() =
        runTest {
            // Given
            prepareScenario(
                cachedOrFetched = failed,
                fetchCurrent = failed,
                isForeground = true,
            )
            val emissions = async { source.customerInfo.take(2).toList() }
            awaitUntil { macStoreBilling.requestedFetchPolicies.size == 2 }
            answerWith(current)

            // When
            comeBackToTheApp()

            // Then
            assertEquals(
                expected = listOf(failed, current),
                actual = emissions.await(),
            )
        }

    @Test
    fun `GIVEN a payment that went through WHEN the person comes back to the app THEN asks nothing more`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = failed,
            fetchCurrent = failed,
            isForeground = true,
        )
        collectInBackground()
        awaitUntil { macStoreBilling.requestedFetchPolicies.size == 2 }
        answerWith(current)
        comeBackToTheApp()
        source.customerInfo.first { customerInfo -> customerInfo == current }
        settle()

        // When
        comeBackToTheApp()
        settle()

        // Then
        assertEquals(
            expected = 3,
            actual = macStoreBilling.requestedFetchPolicies.size,
        )
    }

    @Test
    fun `GIVEN an app in the background WHEN the payment is failed THEN asks only the first customers`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = failed,
            fetchCurrent = failed,
        )

        // When
        collectInBackground()
        settle()

        // Then
        assertEquals(
            expected = seedPolicies,
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    @Test
    fun `GIVEN no failed payment WHEN collecting in the foreground THEN asks only the first customers`() = runTest {
        // Given
        prepareScenario(
            cachedOrFetched = current,
            fetchCurrent = current,
            isForeground = true,
        )

        // When
        collectInBackground()
        settle()

        // Then
        assertEquals(
            expected = seedPolicies,
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    @Test
    fun `GIVEN a failed payment of another entitlement WHEN collecting THEN asks only the first customers`() = runTest {
        // Given
        val customerInfo = createFailedCustomerInfo(
            isActive = true,
            identifier = "Some Other Entitlement",
        )
        prepareScenario(
            cachedOrFetched = customerInfo,
            fetchCurrent = customerInfo,
            isForeground = true,
        )

        // When
        collectInBackground()
        settle()

        // Then
        assertEquals(
            expected = seedPolicies,
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    @Test
    fun `GIVEN a subscription ended unpaid long ago WHEN collecting THEN asks only the first customers`() = runTest {
        // Given
        // Why: past the sixty days the person is plain Free, with no failed payment to wait for.
        val customerInfo = createFailedCustomerInfo(
            isActive = false,
            failedAgo = 90.days,
        )
        prepareScenario(
            cachedOrFetched = customerInfo,
            fetchCurrent = customerInfo,
            isForeground = true,
        )

        // When
        collectInBackground()
        settle()

        // Then
        assertEquals(
            expected = seedPolicies,
            actual = macStoreBilling.requestedFetchPolicies,
        )
    }

    private fun createFailedCustomerInfo(
        isActive: Boolean,
        identifier: String = TEST_PRO_ENTITLEMENT_ID,
        failedAgo: Duration = 1.days,
    ): MacStoreCustomerInfo {
        val failedAtMillis = (Clock.System.now() - failedAgo).toEpochMilliseconds()
        return createCustomerInfo(
            entitlements = listOf(
                createEntitlement(
                    identifier = identifier,
                    expirationDateMillis = failedAtMillis,
                    isActive = isActive,
                    willRenew = false,
                    billingIssueDetectedAtMillis = failedAtMillis,
                ),
            ),
        )
    }

    private fun answerWith(customerInfo: MacStoreCustomerInfo) {
        macStoreBilling.customerInfoByPolicy = MacStoreFetchPolicy.entries.associateWith { customerInfo }
    }

    private fun TestScope.collectInBackground() {
        backgroundScope.launch { source.customerInfo.collect {} }
    }

    // Why: the pauses let the source, on a thread of its own, see the failure and the app leaving before it is back.
    private suspend fun comeBackToTheApp() {
        settle()
        appForegroundStateHolder.onBackgrounded()
        settle()
        appForegroundStateHolder.onForegrounded()
    }

    // Why: long enough, in real time, for a request that should not be sent to have been.
    private suspend fun settle() {
        awaitUntil { macStoreBilling.requestedFetchPolicies.size >= seedPolicies.size }
        withContext(Dispatchers.Default) { delay(settleDuration) }
    }

    private fun prepareScenario(
        cachedOrFetched: MacStoreCustomerInfo?,
        fetchCurrent: MacStoreCustomerInfo?,
        isForeground: Boolean = false,
    ) {
        macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.customerInfoByPolicy = mapOf(
            MacStoreFetchPolicy.CACHED_OR_FETCHED to cachedOrFetched,
            MacStoreFetchPolicy.FETCH_CURRENT to fetchCurrent,
        )
        appForegroundStateHolder = AppForegroundStateHolder().apply { if (isForeground) onForegrounded() }
        source = MacStoreCustomerInfoSource(
            macStoreBilling = macStoreBilling,
            keepFailedPaymentCurrent = KeepFailedPaymentCurrentUseCase(appForegroundStateHolder),
            subscriptionStatusMapper = MacStoreSubscriptionStatusMapper(
                managementUrlMapper = ManagementUrlMapper(),
                storeSubscriptionMapper = StoreSubscriptionMapper(
                    proPlanTypeMapper = ProPlanTypeMapper(),
                    failedPaymentMapper = FailedPaymentMapper(),
                    currentTimestampProvider = { Clock.System.now().toEpochMilliseconds() },
                ),
            ),
        )
    }
}

// Why: the source shares on its own Dispatchers.Default scope, so waiting on it takes real time, not virtual.
private suspend fun awaitUntil(
    timeout: Duration = 2.seconds,
    condition: () -> Boolean,
) {
    withContext(Dispatchers.Default) {
        withTimeout(timeout) {
            while (!condition()) {
                delay(10.milliseconds)
            }
        }
    }
}
