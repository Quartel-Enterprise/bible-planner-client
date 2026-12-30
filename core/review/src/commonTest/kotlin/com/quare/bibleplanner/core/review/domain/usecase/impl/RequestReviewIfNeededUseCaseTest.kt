package com.quare.bibleplanner.core.review.domain.usecase.impl

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.IsReviewMomentCalm
import com.quare.bibleplanner.core.review.fake.FakeReviewPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestReviewIfNeededUseCaseTest {
    private val timeToDecide = 2.seconds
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
                requestInAppReview = { false },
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
            appForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() },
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

    @Test
    fun `GIVEN a moment that is not calm WHEN requesting a review THEN does not ask`() = runTest {
        // Given
        val preferences = preferences()
        var requests = 0
        val requestReview = useCase(
            isReviewMomentCalm = { false },
            requestInAppReview = {
                requests++
                true
            },
            preferences = preferences,
        )

        // When
        requestReview(ReviewTrigger.DAY_COMPLETED)

        // Then
        assertEquals(0, requests)
        assertNull(preferences.getLastPromptedAt())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an achievement that gave up WHEN the next one finds a calm moment THEN asks for the next one`() =
        runTest {
            // Given
            var isCalm = false
            val requestReview = useCase(
                isReviewMomentCalm = { isCalm },
                preferences = preferences(),
            )
            requestReview(ReviewTrigger.DAY_COMPLETED)
            isCalm = true

            // When
            requestReview(ReviewTrigger.BOOK_COMPLETED)

            // Then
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
    fun `GIVEN another request being decided WHEN moving on THEN decides with the screens of the achievement`() =
        runTest {
            // Given
            val appBackStack = AppBackStack()
            val decidedRoutes = mutableListOf<List<NavKey>>()
            val requestReview = useCase(
                isReviewMomentCalm = { shownRoutes ->
                    decidedRoutes += shownRoutes
                    delay(timeToDecide)
                    false
                },
                appBackStack = appBackStack,
                preferences = preferences(),
            )
            launch { requestReview(ReviewTrigger.STREAK_MILESTONE) }
            launch { requestReview(ReviewTrigger.BOOK_COMPLETED) }
            runCurrent()

            // When
            appBackStack.execute(NavigationCommand.Navigate(ThemeNavRoute))
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = listOf<List<NavKey>>(
                    listOf(MainNavRoute),
                    listOf(MainNavRoute),
                ),
                actual = decidedRoutes,
            )
        }

    @Test
    fun `GIVEN a request being decided WHEN another achievement comes THEN watches its moment right away`() = runTest {
        // Given
        var momentsWatched = 0
        val requestReview = useCase(
            isReviewMomentCalm = {
                momentsWatched++
                delay(timeToDecide)
                false
            },
            preferences = preferences(),
        )
        launch { requestReview(ReviewTrigger.BOOK_COMPLETED) }
        runCurrent()

        // When
        launch { requestReview(ReviewTrigger.DAY_COMPLETED) }
        runCurrent()

        // Then
        assertEquals(
            expected = 2,
            actual = momentsWatched,
        )
    }

    @Test
    fun `GIVEN the store is answering WHEN the caller is cancelled THEN still records and tracks the prompt`() =
        runTest {
            // Given
            val preferences = preferences()
            val requestReview = useCase(
                requestInAppReview = {
                    delay(timeToDecide)
                    true
                },
                preferences = preferences,
            )
            val caller = launch { requestReview(ReviewTrigger.DAY_COMPLETED) }
            runCurrent()

            // When
            caller.cancel()
            advanceUntilIdle()

            // Then
            assertEquals(APP_VERSION, preferences.getLastPromptedVersion())
            assertEquals(NOW, preferences.getLastPromptedAt())
            assertEquals(
                listOf(
                    AnalyticsEventNames.IN_APP_REVIEW_REQUESTED to mapOf<String, Any>(
                        AnalyticsParams.TRIGGER to ReviewTrigger.DAY_COMPLETED.analyticsValue,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the waiting time has started WHEN the caller is cancelled THEN asks nothing`() = runTest {
        // Given
        val preferences = preferences()
        var requests = 0
        val requestReview = useCase(
            isReviewMomentCalm = {
                delay(timeToDecide)
                true
            },
            requestInAppReview = {
                requests++
                true
            },
            preferences = preferences,
        )
        val caller = launch { requestReview(ReviewTrigger.DAY_COMPLETED) }
        runCurrent()

        // When
        caller.cancel()
        advanceUntilIdle()

        // Then
        assertEquals(0, requests)
        assertNull(preferences.getLastPromptedAt())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a request waiting for the store to answer another WHEN moving on meanwhile THEN does not ask`() =
        runTest {
            // Given
            val appBackStack = AppBackStack()
            var requests = 0
            val requestReview = useCase(
                requestInAppReview = {
                    requests++
                    delay(timeToDecide)
                    false
                },
                appBackStack = appBackStack,
                preferences = preferences(),
            )
            launch { requestReview(ReviewTrigger.STREAK_MILESTONE) }
            launch { requestReview(ReviewTrigger.BOOK_COMPLETED) }
            runCurrent()

            // When
            appBackStack.execute(NavigationCommand.Navigate(ThemeNavRoute))
            advanceUntilIdle()

            // Then
            assertEquals(1, requests)
        }

    @Test
    fun `GIVEN a request waiting for the store to answer another WHEN leaving the app THEN does not ask`() = runTest {
        // Given
        val appForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() }
        var requests = 0
        val requestReview = useCase(
            requestInAppReview = {
                requests++
                delay(timeToDecide)
                false
            },
            appForegroundStateHolder = appForegroundStateHolder,
            preferences = preferences(),
        )
        launch { requestReview(ReviewTrigger.STREAK_MILESTONE) }
        launch { requestReview(ReviewTrigger.BOOK_COMPLETED) }
        runCurrent()

        // When
        appForegroundStateHolder.onBackgrounded()
        advanceUntilIdle()

        // Then
        assertEquals(1, requests)
    }

    private fun preferences(): FakeReviewPreferences = FakeReviewPreferences(
        firstEligibleAt = NOW,
        lastPromptedAt = null,
        lastPromptedVersion = null,
    )

    private fun useCase(
        shouldRequest: Boolean = true,
        isReviewMomentCalm: IsReviewMomentCalm = IsReviewMomentCalm { true },
        requestInAppReview: RequestInAppReview = RequestInAppReview { true },
        appBackStack: AppBackStack = AppBackStack(),
        appForegroundStateHolder: AppForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() },
        preferences: FakeReviewPreferences,
    ): RequestReviewIfNeededUseCase = RequestReviewIfNeededUseCase(
        shouldRequestReview = { shouldRequest },
        isReviewMomentCalm = isReviewMomentCalm,
        requestInAppReview = requestInAppReview,
        reviewPreferences = preferences,
        currentTimestampProvider = { NOW },
        appBackStack = appBackStack,
        appForegroundStateHolder = appForegroundStateHolder,
        trackEvent = { name, params -> trackedEvents += name to params },
        appVersion = APP_VERSION,
    )

    private companion object {
        const val NOW = 1_000_000_000_000L
        const val APP_VERSION = "1.0.0"
    }
}
