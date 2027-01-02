package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PaymentFailedAnalyticsMapperTest {
    private val failedPayment = FailedPayment(
        detectedTimestamp = 1_800_000_000_000L,
        proEndTimestamp = null,
    )

    @Test
    fun `GIVEN a Pro with a failed payment WHEN mapping the params THEN tells its store and that it is Pro`() {
        // Given
        val status = createPro(store = PurchaseStore.PLAY_STORE)

        // When
        val params = status.toPaymentFailedParams(PaymentFailedSource.SUBSCRIPTION_DETAILS)

        // Then
        assertEquals(
            expected = mapOf(
                AnalyticsParams.SOURCE to "subscription_details",
                AnalyticsParams.STORE to "play_store",
                AnalyticsParams.IS_PRO to true,
            ),
            actual = params,
        )
    }

    @Test
    fun `GIVEN a subscription ended by a failed payment WHEN mapping the params THEN tells that it is not Pro`() {
        // Given
        val status = SubscriptionStatus.EndedByFailedPayment(
            productIdentifier = PRODUCT_ID,
            store = PurchaseStore.APP_STORE,
            managementUrl = null,
            failedPayment = failedPayment,
        )

        // When
        val params = status.toPaymentFailedParams(PaymentFailedSource.STARTUP)

        // Then
        assertEquals(
            expected = mapOf(
                AnalyticsParams.SOURCE to "startup",
                AnalyticsParams.STORE to "app_store",
                AnalyticsParams.IS_PRO to false,
            ),
            actual = params,
        )
    }

    @Test
    fun `GIVEN a Pro of an unknown store WHEN mapping the params THEN tells no store`() {
        // Given
        val status = createPro(store = null)

        // When
        val params = status.toPaymentFailedParams(PaymentFailedSource.PROFILE)

        // Then
        assertEquals(
            expected = mapOf(
                AnalyticsParams.SOURCE to "profile",
                AnalyticsParams.STORE to "none",
                AnalyticsParams.IS_PRO to true,
            ),
            actual = params,
        )
    }

    @Test
    fun `GIVEN a Free status WHEN mapping the params THEN tells no store and that it is not Pro`() {
        // Given
        val status = SubscriptionStatus.Free

        // When
        val params = status.toPaymentFailedParams(PaymentFailedSource.PROFILE)

        // Then
        assertEquals(
            expected = mapOf(
                AnalyticsParams.SOURCE to "profile",
                AnalyticsParams.STORE to "none",
                AnalyticsParams.IS_PRO to false,
            ),
            actual = params,
        )
    }

    private fun createPro(store: PurchaseStore?): SubscriptionStatus = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = PRODUCT_ID,
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = store,
        managementUrl = null,
        failedPayment = failedPayment,
    )

    private companion object {
        const val PRODUCT_ID = "premium-month"
    }
}
