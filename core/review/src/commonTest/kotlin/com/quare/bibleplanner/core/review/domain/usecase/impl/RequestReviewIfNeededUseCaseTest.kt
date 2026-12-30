package com.quare.bibleplanner.core.review.domain.usecase.impl

import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.fake.FakeReviewPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestReviewIfNeededUseCaseTest {
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()

    @Test
    fun `GIVEN the policy rejects the request WHEN requesting a review THEN does nothing`() = runTest {
        // Given
        val preferences = preferences()
        val requestReview = useCase(
            shouldRequest = false,
            preferences = preferences,
        )

        // When
        requestReview(ReviewTrigger.STREAK_MILESTONE)

        // Then
        assertNull(preferences.getLastPromptedVersion())
        assertNull(preferences.getLastPromptedAt())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the native review flow cannot launch WHEN requesting a review THEN does not record or track`() =
        runTest {
            // Given
            val preferences = preferences()
            val requestReview = useCase(
                reviewLaunched = false,
                preferences = preferences,
            )

            // When
            requestReview(ReviewTrigger.PROGRESS_MILESTONE)

            // Then
            assertNull(preferences.getLastPromptedVersion())
            assertNull(preferences.getLastPromptedAt())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the review flow launches WHEN requesting a review THEN records the prompt and tracks the trigger`() =
        runTest {
            // Given
            val preferences = preferences()
            val requestReview = useCase(preferences = preferences)

            // When
            requestReview(ReviewTrigger.BOOK_COMPLETED)

            // Then
            assertEquals(APP_VERSION, preferences.getLastPromptedVersion())
            assertEquals(NOW, preferences.getLastPromptedAt())
            assertEquals(
                listOf(
                    AnalyticsEventNames.IN_APP_REVIEW_REQUESTED to mapOf<String, Any>(
                        AnalyticsParams.TRIGGER to ReviewTrigger.BOOK_COMPLETED.analyticsValue,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN two milestones at once WHEN requesting a review for both THEN asks once`() = runTest {
        // Given
        val preferences = preferences()
        var requests = 0
        val requestReview = RequestReviewIfNeededUseCase(
            shouldRequestReview = { preferences.getLastPromptedVersion() == null },
            isReviewMomentCalm = { true },
            requestInAppReview = {
                requests++
                yield()
                true
            },
            reviewPreferences = preferences,
            currentTimestampProvider = { NOW },
            appBackStack = AppBackStack(),
            trackEvent = { name, params -> trackedEvents += name to params },
            appVersion = APP_VERSION,
        )

        // When
        launch { requestReview(ReviewTrigger.STREAK_MILESTONE) }
        launch { requestReview(ReviewTrigger.PROGRESS_MILESTONE) }
        advanceUntilIdle()

        // Then
        assertEquals(1, requests)
        assertEquals(1, trackedEvents.size)
    }

    private fun preferences(): FakeReviewPreferences = FakeReviewPreferences(
        firstEligibleAt = NOW,
        lastPromptedAt = null,
        lastPromptedVersion = null,
    )

    private fun useCase(
        shouldRequest: Boolean = true,
        reviewLaunched: Boolean = true,
        preferences: FakeReviewPreferences,
    ): RequestReviewIfNeededUseCase = RequestReviewIfNeededUseCase(
        shouldRequestReview = { shouldRequest },
        isReviewMomentCalm = { true },
        requestInAppReview = { reviewLaunched },
        reviewPreferences = preferences,
        currentTimestampProvider = { NOW },
        appBackStack = AppBackStack(),
        trackEvent = { name, params -> trackedEvents += name to params },
        appVersion = APP_VERSION,
    )

    private companion object {
        const val NOW = 1_000_000_000_000L
        const val APP_VERSION = "1.0.0"
    }
}
