package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.StoreSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreSubscriptionMapperTest {
    private val now = 1_800_000_000_000L
    private val purchaseTimestamp = now - 40_000L
    private val expirationTimestamp = now - 10_000L
    private val gracePeriodEndTimestamp = now + 10_000L
    private val billingIssueTimestamp = now - 9_000L
    private val productIdentifier = "com.quare.bibleplanner.premium.monthly"
    private val managementUrl = "https://apps.apple.com/account/subscriptions"
    private val mapper = StoreSubscriptionMapper(
        proPlanTypeMapper = ProPlanTypeMapper(),
        failedPaymentMapper = FailedPaymentMapper(),
        currentTimestampProvider = { now },
    )

    @Test
    fun `GIVEN an active subscription in its extra days WHEN mapping THEN stays Pro with the failed payment`() {
        // Given
        val subscription = createSubscription(
            isActive = true,
            gracePeriodEndTimestamp = gracePeriodEndTimestamp,
            billingIssueTimestamp = billingIssueTimestamp,
        )

        // When
        val status = mapper.map(subscription)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Pro(
                planType = ProPlanType.MONTHLY,
                productIdentifier = productIdentifier,
                purchaseTimestamp = purchaseTimestamp,
                expirationTimestamp = expirationTimestamp,
                willRenew = true,
                store = PurchaseStore.APP_STORE,
                managementUrl = managementUrl,
                failedPayment = FailedPayment(
                    detectedTimestamp = billingIssueTimestamp,
                    proEndTimestamp = gracePeriodEndTimestamp,
                ),
            ),
            actual = status,
        )
    }

    @Test
    fun `GIVEN a subscription ended with its payment failed WHEN mapping THEN tells that it ended by it`() {
        // Given
        val subscription = createSubscription(
            isActive = false,
            gracePeriodEndTimestamp = null,
            billingIssueTimestamp = billingIssueTimestamp,
        )

        // When
        val status = mapper.map(subscription)

        // Then
        assertEquals(
            expected = SubscriptionStatus.EndedByFailedPayment(
                productIdentifier = productIdentifier,
                store = PurchaseStore.APP_STORE,
                managementUrl = managementUrl,
                failedPayment = FailedPayment(
                    detectedTimestamp = billingIssueTimestamp,
                    proEndTimestamp = expirationTimestamp,
                ),
            ),
            actual = status,
        )
    }

    @Test
    fun `GIVEN a subscription ended with its payments made WHEN mapping THEN returns Free`() {
        // Given
        val subscription = createSubscription(
            isActive = false,
            gracePeriodEndTimestamp = null,
            billingIssueTimestamp = null,
        )

        // When
        val status = mapper.map(subscription)

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    private fun createSubscription(
        isActive: Boolean,
        gracePeriodEndTimestamp: Long?,
        billingIssueTimestamp: Long?,
    ): StoreSubscription = StoreSubscription(
        productIdentifier = productIdentifier,
        isActive = isActive,
        willRenew = false,
        purchaseTimestamp = purchaseTimestamp,
        expirationTimestamp = expirationTimestamp,
        gracePeriodEndTimestamp = gracePeriodEndTimestamp,
        unsubscribeTimestamp = null,
        billingIssueTimestamp = billingIssueTimestamp,
        store = PurchaseStore.APP_STORE,
        managementUrl = managementUrl,
    )
}
