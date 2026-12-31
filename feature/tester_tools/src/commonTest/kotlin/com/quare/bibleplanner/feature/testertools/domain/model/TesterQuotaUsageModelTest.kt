package com.quare.bibleplanner.feature.testertools.domain.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class TesterQuotaUsageModelTest {
    private lateinit var usage: TesterQuotaUsageModel

    @Test
    fun `GIVEN less used than the limit WHEN asking if it is spent THEN it is not`() {
        // Given
        prepareScenario(
            used = 2,
            limit = 3,
        )

        // When
        val isSpent = usage.isSpent

        // Then
        assertFalse(isSpent)
    }

    @Test
    fun `GIVEN as much used as the limit WHEN asking if it is spent THEN it is`() {
        // Given
        prepareScenario(
            used = 3,
            limit = 3,
        )

        // When
        val isSpent = usage.isSpent

        // Then
        assertTrue(isSpent)
    }

    @Test
    fun `GIVEN more used than the limit WHEN asking if it is spent THEN it is`() {
        // Given
        prepareScenario(
            used = 5,
            limit = 3,
        )

        // When
        val isSpent = usage.isSpent

        // Then
        assertTrue(isSpent)
    }

    @Test
    fun `GIVEN an allowance turned off with a limit of zero WHEN asking if it is spent THEN it is`() {
        // Given
        prepareScenario(
            used = 0,
            limit = 0,
        )

        // When
        val isSpent = usage.isSpent

        // Then
        assertTrue(isSpent)
    }

    @Test
    fun `GIVEN nothing used WHEN asking if it is untouched THEN it is`() {
        // Given
        prepareScenario(
            used = 0,
            limit = 3,
        )

        // When
        val isUntouched = usage.isUntouched

        // Then
        assertTrue(isUntouched)
    }

    @Test
    fun `GIVEN something used WHEN asking if it is untouched THEN it is not`() {
        // Given
        prepareScenario(
            used = 1,
            limit = 3,
        )

        // When
        val isUntouched = usage.isUntouched

        // Then
        assertFalse(isUntouched)
    }

    @Test
    fun `GIVEN an allowance turned off with nothing used WHEN asking if it is untouched THEN it is`() {
        // Given
        prepareScenario(
            used = 0,
            limit = 0,
        )

        // When
        val isUntouched = usage.isUntouched

        // Then
        assertTrue(isUntouched)
    }

    private fun prepareScenario(
        used: Int,
        limit: Int,
    ) {
        usage = TesterQuotaUsageModel(
            quota = TesterQuota.CHAT,
            used = used,
            limit = limit,
        )
    }
}
