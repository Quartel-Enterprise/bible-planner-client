package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.TEST_MAC_ANNUAL_PRODUCT_ID
import com.quare.bibleplanner.core.provider.billing.data.storekit.TEST_MAC_MONTHLY_PRODUCT_ID
import com.quare.bibleplanner.core.provider.billing.data.storekit.createCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.createEntitlement
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

internal class MacStoreSubscriptionStatusMapperTest {
    private val mapper = MacStoreSubscriptionStatusMapper(
        localDateTimeProvider = LocalDateTimeProvider { millis ->
            Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC)
        },
        proPlanTypeMapper = ProPlanTypeMapper(),
        managementUrlMapper = ManagementUrlMapper(),
    )

    @Test
    fun `GIVEN a customer without active entitlements WHEN mapping THEN returns Free`() {
        // Given
        val customerInfo = createCustomerInfo()

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a customer with only another active entitlement WHEN mapping THEN returns Free`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(createEntitlement(identifier = "Some Other Entitlement")),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN the Pro entitlement next to another one WHEN mapping THEN returns Pro from the Pro entitlement`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(
                createEntitlement(
                    identifier = "Some Other Entitlement",
                    productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID,
                ),
                createEntitlement(productIdentifier = TEST_MAC_ANNUAL_PRODUCT_ID),
            ),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = ProPlanType.ANNUAL,
            actual = pro.planType,
        )
    }

    @Test
    fun `GIVEN the Mac monthly product WHEN mapping THEN returns a monthly plan`() {
        // Given
        val customerInfo = buildProCustomerInfo(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = ProPlanType.MONTHLY,
            actual = assertIs<SubscriptionStatus.Pro>(status).planType,
        )
    }

    @Test
    fun `GIVEN the Mac annual product WHEN mapping THEN returns an annual plan`() {
        // Given
        val customerInfo = buildProCustomerInfo(productIdentifier = TEST_MAC_ANNUAL_PRODUCT_ID)

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = ProPlanType.ANNUAL,
            actual = assertIs<SubscriptionStatus.Pro>(status).planType,
        )
    }

    @Test
    fun `GIVEN the iOS monthly product WHEN mapping THEN returns a monthly plan`() {
        // Given
        val customerInfo = buildProCustomerInfo(productIdentifier = "com.quare.bibleplanner.premium.monthly")

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = ProPlanType.MONTHLY,
            actual = assertIs<SubscriptionStatus.Pro>(status).planType,
        )
    }

    @Test
    fun `GIVEN an unknown product WHEN mapping THEN returns Pro with an unknown plan`() {
        // Given
        val customerInfo = buildProCustomerInfo(productIdentifier = "a.promotional.product")

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = ProPlanType.UNKNOWN,
            actual = assertIs<SubscriptionStatus.Pro>(status).planType,
        )
    }

    @Test
    fun `GIVEN purchase and expiration dates WHEN mapping THEN maps them from epoch millis`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(
                createEntitlement(
                    latestPurchaseDateMillis = Instant.parse("2026-01-06T21:23:11Z").toEpochMilliseconds(),
                    expirationDateMillis = Instant.parse("2026-02-06T21:23:11Z").toEpochMilliseconds(),
                ),
            ),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = listOf(
                LocalDateTime.parse("2026-01-06T21:23:11"),
                LocalDateTime.parse("2026-02-06T21:23:11"),
            ),
            actual = listOf(
                pro.purchaseDate,
                pro.expirationDate,
            ),
        )
    }

    @Test
    fun `GIVEN no purchase nor expiration date WHEN mapping THEN leaves both dates null`() {
        // Given
        val customerInfo = buildProCustomerInfo(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)

        // When
        val status = mapper.map(customerInfo)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.purchaseDate)
        assertNull(pro.expirationDate)
    }

    @Test
    fun `GIVEN a subscription that will not renew WHEN mapping THEN carries willRenew false`() {
        // Given
        val customerInfo = createCustomerInfo(activeEntitlements = listOf(createEntitlement(willRenew = false)))

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = false,
            actual = assertIs<SubscriptionStatus.Pro>(status).willRenew,
        )
    }

    @Test
    fun `GIVEN Pro bought on the Play Store WHEN mapping THEN returns Pro carrying that store`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(
                createEntitlement(
                    productIdentifier = "bibleplanner.premium:bibleplanner-premium-year",
                    store = PurchaseStore.PLAY_STORE,
                ),
            ),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = PurchaseStore.PLAY_STORE to ProPlanType.ANNUAL,
            actual = pro.store to pro.planType,
        )
    }

    @Test
    fun `GIVEN Pro bought on the web WHEN mapping THEN returns Pro carrying the web store`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(
                createEntitlement(
                    productIdentifier = "prod_web_2",
                    store = PurchaseStore.WEB,
                ),
            ),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = PurchaseStore.WEB,
            actual = assertIs<SubscriptionStatus.Pro>(status).store,
        )
    }

    @Test
    fun `GIVEN urls for the subscription and the customer WHEN mapping THEN carries the one of the subscription`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(createEntitlement(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)),
            managementUrl = CUSTOMER_URL,
            subscriptionManagementUrls = mapOf(TEST_MAC_MONTHLY_PRODUCT_ID to SUBSCRIPTION_URL),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = assertIs<SubscriptionStatus.Pro>(status).managementUrl,
        )
    }

    @Test
    fun `GIVEN a management url only for another product WHEN mapping THEN carries the one of the customer`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(createEntitlement(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)),
            managementUrl = CUSTOMER_URL,
            subscriptionManagementUrls = mapOf(TEST_MAC_ANNUAL_PRODUCT_ID to SUBSCRIPTION_URL),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = CUSTOMER_URL,
            actual = assertIs<SubscriptionStatus.Pro>(status).managementUrl,
        )
    }

    @Test
    fun `GIVEN only an http management url WHEN mapping THEN carries no management url`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(createEntitlement(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)),
            managementUrl = "http://apps.apple.com/account/subscriptions",
            subscriptionManagementUrls = mapOf(TEST_MAC_MONTHLY_PRODUCT_ID to "http://example.com/manage"),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertNull(assertIs<SubscriptionStatus.Pro>(status).managementUrl)
    }

    @Test
    fun `GIVEN an http subscription url and an https customer url WHEN mapping THEN carries the https one`() {
        // Given
        val customerInfo = createCustomerInfo(
            activeEntitlements = listOf(createEntitlement(productIdentifier = TEST_MAC_MONTHLY_PRODUCT_ID)),
            managementUrl = CUSTOMER_URL,
            subscriptionManagementUrls = mapOf(TEST_MAC_MONTHLY_PRODUCT_ID to "http://example.com/manage"),
        )

        // When
        val status = mapper.map(customerInfo)

        // Then
        assertEquals(
            expected = CUSTOMER_URL,
            actual = assertIs<SubscriptionStatus.Pro>(status).managementUrl,
        )
    }

    private fun buildProCustomerInfo(productIdentifier: String): MacStoreCustomerInfo =
        createCustomerInfo(activeEntitlements = listOf(createEntitlement(productIdentifier = productIdentifier)))

    private companion object {
        const val SUBSCRIPTION_URL = "https://apps.apple.com/account/subscriptions"
        const val CUSTOMER_URL = "https://billing.example.com/manage"
    }
}
