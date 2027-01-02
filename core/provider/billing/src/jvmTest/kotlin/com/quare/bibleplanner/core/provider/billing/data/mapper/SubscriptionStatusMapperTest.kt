package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.dto.SubscriberResponseDto
import com.quare.bibleplanner.core.provider.billing.data.dto.SubscriptionDto
import com.quare.bibleplanner.core.provider.billing.data.dto.TEST_MONTHLY_PRODUCT_ID
import com.quare.bibleplanner.core.provider.billing.data.dto.TEST_REQUEST_DATE_MILLIS
import com.quare.bibleplanner.core.provider.billing.data.dto.freeSubscriberResponse
import com.quare.bibleplanner.core.provider.billing.data.dto.proSubscriberResponse
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal class SubscriptionStatusMapperTest {
    private val requestInstant = Instant.fromEpochMilliseconds(TEST_REQUEST_DATE_MILLIS)
    private lateinit var mapper: SubscriptionStatusMapper

    @Test
    fun `GIVEN an active entitlement WHEN mapping THEN returns Pro`() {
        // When
        val status = mapper.map(proSubscriberResponse())

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = ProPlanType.MONTHLY,
            actual = pro.planType,
        )
        assertEquals(
            expected = true,
            actual = pro.willRenew,
        )
    }

    @Test
    fun `GIVEN an expired entitlement WHEN mapping THEN returns Free`() {
        // When
        val status = mapper.map(proSubscriberResponse(expiresDate = "2026-01-06T22:23:11Z"))

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN an expired entitlement with a running grace period WHEN mapping THEN returns Pro`() {
        // When
        val status = mapper.map(
            proSubscriberResponse(
                expiresDate = "2026-01-06T22:23:11Z",
                gracePeriodExpiresDate = "2099-01-06T22:23:11Z",
            ),
        )

        // Then
        assertIs<SubscriptionStatus.Pro>(status)
    }

    @Test
    fun `GIVEN an entitlement without expiration WHEN mapping THEN returns Pro`() {
        // When
        val status = mapper.map(proSubscriberResponse(expiresDate = null))

        // Then
        assertIs<SubscriptionStatus.Pro>(status)
    }

    @Test
    fun `GIVEN an unsubscribed subscription WHEN mapping THEN returns Pro that does not renew`() {
        // When
        val status = mapper.map(proSubscriberResponse(unsubscribeDetectedAt = "2026-01-06T18:24:02Z"))

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = false,
            actual = pro.willRenew,
        )
    }

    @Test
    fun `GIVEN a subscriber without entitlements WHEN mapping THEN returns Free`() {
        // When
        val status = mapper.map(freeSubscriberResponse())

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a missing subscriber WHEN mapping THEN returns Free`() {
        // When
        val status = mapper.map(null)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN an active entitlement WHEN mapping THEN maps its purchase date`() {
        // When
        val status = mapper.map(proSubscriberResponse())

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = Instant.parse("2026-01-06T21:23:11Z").toEpochMilliseconds(),
            actual = pro.purchaseTimestamp,
        )
    }

    @Test
    fun `GIVEN an entitlement granted by the Play Store WHEN mapping THEN maps that store`() {
        // When
        val status = mapper.map(proSubscriberResponse(store = "play_store"))

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = PurchaseStore.PLAY_STORE,
            actual = pro.store,
        )
    }

    @Test
    fun `GIVEN an entitlement granted by web billing WHEN mapping THEN maps the store as web`() {
        // When
        val status = mapper.map(proSubscriberResponse(store = "rc_billing"))

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = PurchaseStore.WEB,
            actual = pro.store,
        )
    }

    @Test
    fun `GIVEN an entitlement without a purchase store WHEN mapping THEN maps the store as null`() {
        // When
        val status = mapper.map(proSubscriberResponse(store = "promotional"))

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.store)
    }

    @Test
    fun `GIVEN a management url at both levels WHEN mapping THEN carries the one of the subscription`() {
        // Given
        val response = proSubscriberResponse(
            subscriptionManagementUrl = SUBSCRIPTION_URL,
            customerManagementUrl = CUSTOMER_URL,
        )

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN a management url only for the subscription WHEN mapping THEN carries it`() {
        // Given
        val response = proSubscriberResponse(subscriptionManagementUrl = SUBSCRIPTION_URL)

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN a management url only for the customer WHEN mapping THEN carries it`() {
        // Given
        val response = proSubscriberResponse(customerManagementUrl = CUSTOMER_URL)

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = CUSTOMER_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN no management url at either level WHEN mapping THEN returns Pro without one`() {
        // Given
        val response = proSubscriberResponse()

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.managementUrl)
    }

    @Test
    fun `GIVEN a subscription url that is not an https page WHEN mapping THEN falls back to the one of the customer`() {
        // Given
        val response = proSubscriberResponse(
            subscriptionManagementUrl = "http://pay.rev.cat/subscription",
            customerManagementUrl = CUSTOMER_URL,
        )

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = CUSTOMER_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN urls that are not https pages at both levels WHEN mapping THEN returns Pro without one`() {
        // Given
        val response = proSubscriberResponse(
            subscriptionManagementUrl = "itms-apps://apps.apple.com/account/subscriptions",
            customerManagementUrl = "http://pay.rev.cat/customer",
        )

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.managementUrl)
    }

    @Test
    fun `GIVEN only a subscription of another product WHEN mapping THEN ignores its url for the one of the customer`() {
        // Given
        val response = proSubscriberResponse(customerManagementUrl = CUSTOMER_URL)
            .withSubscriptions(mapOf(OTHER_PRODUCT_ID to subscription(managementUrl = OTHER_SUBSCRIPTION_URL)))

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = CUSTOMER_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN only a subscription of another product and no customer url WHEN mapping THEN carries no url`() {
        // Given
        val response = proSubscriberResponse()
            .withSubscriptions(mapOf(OTHER_PRODUCT_ID to subscription(managementUrl = OTHER_SUBSCRIPTION_URL)))

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.managementUrl)
    }

    @Test
    fun `GIVEN subscriptions of the entitlement product and of another WHEN mapping THEN carries the first one`() {
        // Given
        val response = proSubscriberResponse(customerManagementUrl = OTHER_SUBSCRIPTION_URL)
            .withSubscriptions(
                mapOf(
                    OTHER_PRODUCT_ID to subscription(managementUrl = OTHER_SUBSCRIPTION_URL),
                    TEST_MONTHLY_PRODUCT_ID to subscription(managementUrl = SUBSCRIPTION_URL),
                ),
            )

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN no subscriptions and a customer url WHEN mapping THEN carries the one of the customer`() {
        // Given
        val response = proSubscriberResponse(customerManagementUrl = CUSTOMER_URL).withSubscriptions(emptyMap())

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = CUSTOMER_URL,
            actual = pro.managementUrl,
        )
    }

    @Test
    fun `GIVEN no subscriptions and no customer url WHEN mapping THEN returns Pro without one`() {
        // Given
        val response = proSubscriberResponse().withSubscriptions(emptyMap())

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertNull(pro.managementUrl)
    }

    @Test
    fun `GIVEN a subscription url from each store WHEN mapping THEN carries it whatever the store`() {
        // Given
        val stores = listOf("rc_billing", "stripe", "app_store")

        // When
        val urls = stores.map { store ->
            val status = mapper.map(
                proSubscriberResponse(
                    store = store,
                    subscriptionManagementUrl = SUBSCRIPTION_URL,
                    customerManagementUrl = CUSTOMER_URL,
                ),
            )
            (status as? SubscriptionStatus.Pro)?.managementUrl
        }

        // Then
        assertEquals(
            expected = List(stores.size) { SUBSCRIPTION_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an expired entitlement with management urls WHEN mapping THEN returns Free`() {
        // Given
        val response = proSubscriberResponse(
            expiresDate = "2026-01-06T22:23:11Z",
            subscriptionManagementUrl = SUBSCRIPTION_URL,
            customerManagementUrl = CUSTOMER_URL,
        )

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a customer url without entitlements WHEN mapping THEN returns Free`() {
        // Given
        val free = freeSubscriberResponse()
        val response = free.copy(subscriber = free.subscriber.copy(managementUrl = CUSTOMER_URL))

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN an active entitlement without a billing issue WHEN mapping THEN carries no failed payment`() {
        // When
        val status = mapper.map(proSubscriberResponse())

        // Then
        assertNull(assertIs<SubscriptionStatus.Pro>(status).failedPayment)
    }

    @Test
    fun `GIVEN a billing issue before the expiration WHEN mapping THEN returns Pro with the failed payment`() {
        // Given
        val response = proSubscriberResponse(
            expiresDate = getDateAfterRequest(1.days),
            billingIssuesDetectedAt = getDateAfterRequest(-1.days),
        )

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = FailedPayment(
                detectedTimestamp = getTimestampAfterRequest(-1.days),
                proEndTimestamp = getTimestampAfterRequest(1.days),
            ),
            actual = assertIs<SubscriptionStatus.Pro>(status).failedPayment,
        )
    }

    @Test
    fun `GIVEN a billing issue in the grace period WHEN mapping THEN returns a renewing Pro that ends with it`() {
        // Given
        val response = proSubscriberResponse(
            expiresDate = getDateAfterRequest(-1.days),
            gracePeriodExpiresDate = getDateAfterRequest(6.days),
            billingIssuesDetectedAt = getDateAfterRequest(-1.days),
        )

        // When
        val status = mapper.map(response)

        // Then
        val pro = assertIs<SubscriptionStatus.Pro>(status)
        assertEquals(
            expected = FailedPayment(
                detectedTimestamp = getTimestampAfterRequest(-1.days),
                proEndTimestamp = getTimestampAfterRequest(6.days),
            ),
            actual = pro.failedPayment,
        )
        assertEquals(
            expected = true,
            actual = pro.willRenew,
        )
    }

    @Test
    fun `GIVEN a billing issue and an unsubscribe WHEN mapping THEN returns Pro that does not renew`() {
        // Given
        val response = proSubscriberResponse(
            unsubscribeDetectedAt = getDateAfterRequest(-1.days),
            billingIssuesDetectedAt = getDateAfterRequest(-2.days),
        )

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = false,
            actual = assertIs<SubscriptionStatus.Pro>(status).willRenew,
        )
    }

    @Test
    fun `GIVEN a grace period that ended unpaid WHEN mapping THEN returns ended by the failed payment`() {
        // Given
        val response = proSubscriberResponse(
            expiresDate = getDateAfterRequest(-8.days),
            gracePeriodExpiresDate = getDateAfterRequest(-1.days),
            billingIssuesDetectedAt = getDateAfterRequest(-8.days),
            store = "rc_billing",
            subscriptionManagementUrl = SUBSCRIPTION_URL,
        )

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = SubscriptionStatus.EndedByFailedPayment(
                productIdentifier = TEST_MONTHLY_PRODUCT_ID,
                store = PurchaseStore.WEB,
                managementUrl = SUBSCRIPTION_URL,
                failedPayment = FailedPayment(
                    detectedTimestamp = getTimestampAfterRequest(-8.days),
                    proEndTimestamp = getTimestampAfterRequest(-1.days),
                ),
            ),
            actual = status,
        )
    }

    @Test
    fun `GIVEN a subscription ended unpaid sixty days ago WHEN mapping THEN returns Free`() {
        // Given
        val response = proSubscriberResponse(
            expiresDate = getDateAfterRequest(-60.days),
            billingIssuesDetectedAt = getDateAfterRequest(-60.days),
        )

        // When
        val status = mapper.map(response)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a billing issue of another subscription WHEN mapping THEN carries no failed payment`() {
        // Given
        val response = proSubscriberResponse().withSubscriptions(
            mapOf(
                OTHER_PRODUCT_ID to subscription(managementUrl = null)
                    .copy(billingIssuesDetectedAt = getDateAfterRequest(-1.days)),
                TEST_MONTHLY_PRODUCT_ID to subscription(managementUrl = null),
            ),
        )

        // When
        val status = mapper.map(response)

        // Then
        assertNull(assertIs<SubscriptionStatus.Pro>(status).failedPayment)
    }

    @BeforeTest
    fun setUp() {
        mapper = SubscriptionStatusMapper(
            proPlanTypeMapper = ProPlanTypeMapper(),
            proEntitlementMapper = ProEntitlementMapper(EpochMillisMapper()),
            epochMillisMapper = EpochMillisMapper(),
            purchaseStoreMapper = PurchaseStoreMapper(),
            managementUrlMapper = ManagementUrlMapper(),
            failedPaymentMapper = FailedPaymentMapper(),
        )
    }

    private fun getDateAfterRequest(duration: Duration): String = (requestInstant + duration).toString()

    private fun getTimestampAfterRequest(duration: Duration): Long = (requestInstant + duration).toEpochMilliseconds()

    private fun SubscriberResponseDto.withSubscriptions(
        subscriptions: Map<String, SubscriptionDto>,
    ): SubscriberResponseDto = copy(subscriber = subscriber.copy(subscriptions = subscriptions))

    private fun subscription(managementUrl: String?): SubscriptionDto = SubscriptionDto(
        unsubscribeDetectedAt = null,
        billingIssuesDetectedAt = null,
        store = "rc_billing",
        managementUrl = managementUrl,
    )

    private companion object {
        const val SUBSCRIPTION_URL = "https://pay.rev.cat/subscription"
        const val CUSTOMER_URL = "https://pay.rev.cat/customer"
        const val OTHER_PRODUCT_ID = "com.quare.bibleplanner.premium.annual"
        const val OTHER_SUBSCRIPTION_URL = "https://apps.apple.com/account/subscriptions"
    }
}
