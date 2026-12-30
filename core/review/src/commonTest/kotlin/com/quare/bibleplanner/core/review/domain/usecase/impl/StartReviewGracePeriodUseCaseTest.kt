package com.quare.bibleplanner.core.review.domain.usecase.impl

import com.quare.bibleplanner.core.review.fake.FakeReviewPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StartReviewGracePeriodUseCaseTest {
    private lateinit var preferences: FakeReviewPreferences
    private lateinit var useCase: StartReviewGracePeriodUseCase

    @Test
    fun `GIVEN an install with no recorded opening WHEN the app opens THEN records it now`() = runTest {
        // Given
        prepareScenario(firstEligibleAt = null)

        // When
        useCase()

        // Then
        assertEquals(
            expected = NOW,
            actual = preferences.getFirstEligibleAt(),
        )
    }

    @Test
    fun `GIVEN a recorded opening WHEN the app opens again THEN keeps the first one`() = runTest {
        // Given
        prepareScenario(firstEligibleAt = FIRST_OPENED_AT)

        // When
        useCase()

        // Then
        assertEquals(
            expected = FIRST_OPENED_AT,
            actual = preferences.getFirstEligibleAt(),
        )
    }

    private fun prepareScenario(firstEligibleAt: Long?) {
        preferences = FakeReviewPreferences(
            firstEligibleAt = firstEligibleAt,
            lastPromptedAt = null,
            lastPromptedVersion = null,
        )
        useCase = StartReviewGracePeriodUseCase(
            reviewPreferences = preferences,
            currentTimestampProvider = { NOW },
        )
    }

    private companion object {
        const val NOW = 1_000_000_000_000L
        const val FIRST_OPENED_AT = 900_000_000_000L
    }
}
