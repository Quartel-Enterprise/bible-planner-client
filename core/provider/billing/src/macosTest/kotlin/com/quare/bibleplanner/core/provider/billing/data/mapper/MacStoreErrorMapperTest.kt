package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreErrorCode
import com.quare.bibleplanner.core.provider.billing.data.storekit.createError
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class MacStoreErrorMapperTest {
    private val mapper = MacStoreErrorMapper()

    @Test
    fun `GIVEN a cancelled purchase WHEN mapping THEN returns UserCancelled`() {
        // Given
        val error = createError(code = MacStoreErrorCode.PURCHASE_CANCELLED)

        // When
        val result = mapper.map(error)

        // Then
        assertIs<BillingException.UserCancelled>(result)
    }

    @Test
    fun `GIVEN a network error WHEN mapping THEN returns NetworkError`() {
        // Given
        val error = createError(code = MacStoreErrorCode.NETWORK)

        // When
        val result = mapper.map(error)

        // Then
        assertIs<BillingException.NetworkError>(result)
    }

    @Test
    fun `GIVEN a payment waiting for approval WHEN mapping THEN returns PaymentPending`() {
        // Given
        val error = createError(code = MacStoreErrorCode.PAYMENT_PENDING)

        // When
        val result = mapper.map(error)

        // Then
        assertIs<BillingException.PaymentPending>(result)
    }

    @Test
    fun `GIVEN any other error with a message WHEN mapping THEN returns Unknown carrying the message`() {
        // Given
        val error = createError(
            code = MacStoreErrorCode.OTHER,
            message = "The store is unavailable",
        )

        // When
        val result = mapper.map(error)

        // Then
        assertEquals(
            expected = BillingException.Unknown("The store is unavailable"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN any other error without a message WHEN mapping THEN returns Unknown without a message`() {
        // Given
        val error = createError(code = MacStoreErrorCode.OTHER)

        // When
        val result = mapper.map(error)

        // Then
        assertEquals(
            expected = BillingException.Unknown(null),
            actual = result,
        )
    }
}
