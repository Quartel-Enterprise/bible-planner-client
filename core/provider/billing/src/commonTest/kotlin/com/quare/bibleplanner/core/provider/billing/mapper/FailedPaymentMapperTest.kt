package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

internal class FailedPaymentMapperTest {
    private val recoveryWindow = 60.days
    private val mapper = FailedPaymentMapper()

    @Test
    fun `GIVEN no billing issue WHEN mapping the failed payment THEN returns null`() {
        // Given
        val billingIssueTimestamp: Long? = null

        // When
        val failedPayment = mapper.mapOrNull(
            billingIssueTimestamp = billingIssueTimestamp,
            expirationTimestamp = EARLIER_TIMESTAMP,
            gracePeriodEndTimestamp = LATER_TIMESTAMP,
        )

        // Then
        assertNull(failedPayment)
    }

    @Test
    fun `GIVEN a grace period past the expiration WHEN mapping the failed payment THEN Pro ends with it`() {
        // Given
        val gracePeriodEndTimestamp = LATER_TIMESTAMP

        // When
        val failedPayment = mapper.mapOrNull(
            billingIssueTimestamp = DETECTED_TIMESTAMP,
            expirationTimestamp = EARLIER_TIMESTAMP,
            gracePeriodEndTimestamp = gracePeriodEndTimestamp,
        )

        // Then
        assertEquals(
            expected = createFailedPayment(proEndTimestamp = gracePeriodEndTimestamp),
            actual = failedPayment,
        )
    }

    @Test
    fun `GIVEN an expiration past the grace period WHEN mapping the failed payment THEN Pro ends with the first`() {
        // Given
        val expirationTimestamp = LATER_TIMESTAMP

        // When
        val failedPayment = mapper.mapOrNull(
            billingIssueTimestamp = DETECTED_TIMESTAMP,
            expirationTimestamp = expirationTimestamp,
            gracePeriodEndTimestamp = EARLIER_TIMESTAMP,
        )

        // Then
        assertEquals(
            expected = createFailedPayment(proEndTimestamp = expirationTimestamp),
            actual = failedPayment,
        )
    }

    @Test
    fun `GIVEN no grace period WHEN mapping the failed payment THEN Pro ends with the expiration`() {
        // Given
        val expirationTimestamp = EARLIER_TIMESTAMP

        // When
        val failedPayment = mapper.mapOrNull(
            billingIssueTimestamp = DETECTED_TIMESTAMP,
            expirationTimestamp = expirationTimestamp,
            gracePeriodEndTimestamp = null,
        )

        // Then
        assertEquals(
            expected = createFailedPayment(proEndTimestamp = expirationTimestamp),
            actual = failedPayment,
        )
    }

    @Test
    fun `GIVEN neither an expiration nor a grace period WHEN mapping the failed payment THEN the end is unknown`() {
        // Given
        val billingIssueTimestamp = DETECTED_TIMESTAMP

        // When
        val failedPayment = mapper.mapOrNull(
            billingIssueTimestamp = billingIssueTimestamp,
            expirationTimestamp = null,
            gracePeriodEndTimestamp = null,
        )

        // Then
        assertEquals(
            expected = createFailedPayment(proEndTimestamp = null),
            actual = failedPayment,
        )
    }

    @Test
    fun `GIVEN a billing issue and no unsubscribe WHEN mapping the renewal THEN it is still on`() {
        // Given
        val willRenewInSdk = false

        // When
        val willRenew = mapper.mapWillRenew(
            willRenew = willRenewInSdk,
            billingIssueTimestamp = DETECTED_TIMESTAMP,
            unsubscribeTimestamp = null,
        )

        // Then
        assertTrue(willRenew)
    }

    @Test
    fun `GIVEN a billing issue and an unsubscribe WHEN mapping the renewal THEN it is off`() {
        // Given
        val willRenewInSdk = false

        // When
        val willRenew = mapper.mapWillRenew(
            willRenew = willRenewInSdk,
            billingIssueTimestamp = DETECTED_TIMESTAMP,
            unsubscribeTimestamp = EARLIER_TIMESTAMP,
        )

        // Then
        assertFalse(willRenew)
    }

    @Test
    fun `GIVEN no billing issue WHEN mapping the renewal THEN keeps the value of the SDK`() {
        // Given
        val sdkValues = listOf(true, false)

        // When
        val mappedValues = sdkValues.map { willRenew ->
            mapper.mapWillRenew(
                willRenew = willRenew,
                billingIssueTimestamp = null,
                unsubscribeTimestamp = null,
            )
        }

        // Then
        assertEquals(
            expected = sdkValues,
            actual = mappedValues,
        )
    }

    @Test
    fun `GIVEN no failed payment WHEN mapping an ended subscription THEN returns Free`() {
        // Given
        val failedPayment: FailedPayment? = null

        // When
        val status = mapEnded(
            failedPayment = failedPayment,
            nowTimestamp = LATER_TIMESTAMP,
        )

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a failed payment less than sixty days after Pro ended WHEN mapping THEN returns ended by it`() {
        // Given
        val failedPayment = createFailedPayment(proEndTimestamp = LATER_TIMESTAMP)

        // When
        val status = mapEnded(
            failedPayment = failedPayment,
            nowTimestamp = LATER_TIMESTAMP + (recoveryWindow - 1.milliseconds).inWholeMilliseconds,
        )

        // Then
        assertEquals(
            expected = createEnded(failedPayment),
            actual = status,
        )
    }

    @Test
    fun `GIVEN a failed payment sixty days after Pro ended WHEN mapping THEN returns Free`() {
        // Given
        val failedPayment = createFailedPayment(proEndTimestamp = LATER_TIMESTAMP)

        // When
        val status = mapEnded(
            failedPayment = failedPayment,
            nowTimestamp = LATER_TIMESTAMP + recoveryWindow.inWholeMilliseconds,
        )

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    @Test
    fun `GIVEN an unknown end less than sixty days after the detection WHEN mapping THEN returns ended by it`() {
        // Given
        val failedPayment = createFailedPayment(proEndTimestamp = null)

        // When
        val status = mapEnded(
            failedPayment = failedPayment,
            nowTimestamp = DETECTED_TIMESTAMP + (recoveryWindow - 1.milliseconds).inWholeMilliseconds,
        )

        // Then
        assertEquals(
            expected = createEnded(failedPayment),
            actual = status,
        )
    }

    @Test
    fun `GIVEN an unknown end sixty days after the detection WHEN mapping THEN returns Free`() {
        // Given
        val failedPayment = createFailedPayment(proEndTimestamp = null)

        // When
        val status = mapEnded(
            failedPayment = failedPayment,
            nowTimestamp = DETECTED_TIMESTAMP + recoveryWindow.inWholeMilliseconds,
        )

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    private fun mapEnded(
        failedPayment: FailedPayment?,
        nowTimestamp: Long,
    ): SubscriptionStatus = mapper.mapEnded(
        failedPayment = failedPayment,
        productIdentifier = PRODUCT_ID,
        store = PurchaseStore.WEB,
        managementUrl = MANAGEMENT_URL,
        nowTimestamp = nowTimestamp,
    )

    private fun createEnded(failedPayment: FailedPayment): SubscriptionStatus = SubscriptionStatus.EndedByFailedPayment(
        productIdentifier = PRODUCT_ID,
        store = PurchaseStore.WEB,
        managementUrl = MANAGEMENT_URL,
        failedPayment = failedPayment,
    )

    private fun createFailedPayment(proEndTimestamp: Long?): FailedPayment = FailedPayment(
        detectedTimestamp = DETECTED_TIMESTAMP,
        proEndTimestamp = proEndTimestamp,
    )

    private companion object {
        const val PRODUCT_ID = "prod_web_1"
        const val MANAGEMENT_URL = "https://pay.rev.cat/portal"
        const val DETECTED_TIMESTAMP = 1_800_000_000_000L
        const val EARLIER_TIMESTAMP = 1_800_000_100_000L
        const val LATER_TIMESTAMP = 1_801_000_000_000L
    }
}
