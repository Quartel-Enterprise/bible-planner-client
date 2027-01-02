package com.quare.bibleplanner.core.provider.billing.data.source

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createProCustomerInfo
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class MacStoreCustomerInfoSourceTest {
    private val cached = createCustomerInfo(managementUrl = "https://example.com/cached")
    private val current = createProCustomerInfo()
    private val stopTimeoutWithMargin = 10.seconds
    private val pushed = createCustomerInfo(managementUrl = "https://example.com/pushed")

    private lateinit var macStoreBilling: FakeMacStoreBilling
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

    private fun prepareScenario(
        cachedOrFetched: MacStoreCustomerInfo?,
        fetchCurrent: MacStoreCustomerInfo?,
    ) {
        macStoreBilling = FakeMacStoreBilling()
        macStoreBilling.customerInfoByPolicy = mapOf(
            MacStoreFetchPolicy.CACHED_OR_FETCHED to cachedOrFetched,
            MacStoreFetchPolicy.FETCH_CURRENT to fetchCurrent,
        )
        source = MacStoreCustomerInfoSource(
            macStoreBilling = macStoreBilling,
            keepFailedPaymentCurrent = KeepFailedPaymentCurrentUseCase(AppForegroundStateHolder()),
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
