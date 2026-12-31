package com.quare.bibleplanner.core.review.domain.usecase.impl

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.covers.testing.FakeBookFinales
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.TrackedEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.StartReviewGracePeriod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveReviewMomentsUseCaseTest {
    private val timeAwayToEndVisit = 30.minutes
    private val paywall = PaywallNavRoute(source = PaywallEntrySource.PROFILE_MENU)
    private var now = OPENED_AT
    private var gracePeriodStarts = 0
    private val requests = mutableListOf<ReviewTrigger>()
    private val routesAtRequests = mutableListOf<List<NavKey>>()
    private lateinit var appBackStack: AppBackStack
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder
    private lateinit var trackedEventNames: TrackedEventNames
    private lateinit var bookCompletionNotifier: BookCompletionNotifier
    private lateinit var bookFinales: FakeBookFinales
    private lateinit var reviewSession: ReviewSession
    private lateinit var observing: Job

    @Test
    fun `GIVEN the app just started WHEN it stays open THEN the grace period starts once and nothing is asked`() =
        runTest {
            // Given
            prepareScenario()

            // When
            advanceTimeBy(1.days)

            // Then
            assertEquals(1, gracePeriodStarts)
            assertEquals(emptyList(), requests)
            assertTrue(observing.isActive)
        }

    @Test
    fun `GIVEN the app open for a day WHEN a book is completed THEN asks once for the completed book`() = runTest {
        // Given
        prepareScenario()
        advanceTimeBy(1.days)

        // When
        bookCompletionNotifier.onBookCompleted(BookId.GEN)
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.BOOK_COMPLETED), requests)
    }

    @Test
    fun `GIVEN a book already asked for WHEN another book is completed THEN asks again`() = runTest {
        // Given
        prepareScenario()
        bookCompletionNotifier.onBookCompleted(BookId.GEN)
        runCurrent()

        // When
        bookCompletionNotifier.onBookCompleted(BookId.EXO)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                ReviewTrigger.BOOK_COMPLETED,
                ReviewTrigger.BOOK_COMPLETED,
            ),
            actual = requests,
        )
    }

    // What the request sees as shown is the back stack at the time it is made.
    @Test
    fun `GIVEN a book still being decided WHEN another is completed before moving on THEN asks for its own screens`() =
        runTest {
            // Given
            prepareScenario(timeToDecide = 2.seconds)
            bookCompletionNotifier.onBookCompleted(BookId.GEN)
            advanceTimeBy(1.seconds)

            // When
            bookCompletionNotifier.onBookCompleted(BookId.EXO)
            runCurrent()
            appBackStack.execute(NavigationCommand.Navigate(ThemeNavRoute))
            advanceTimeBy(5.seconds)

            // Then
            assertEquals(
                expected = listOf<List<NavKey>>(
                    listOf(MainNavRoute),
                    listOf(MainNavRoute),
                ),
                actual = routesAtRequests,
            )
        }

    @Test
    fun `GIVEN a calm visit WHEN a paywall opens THEN the visit is interrupted`() = runTest {
        // Given
        prepareScenario()

        // When
        appBackStack.execute(NavigationCommand.Navigate(paywall))
        runCurrent()

        // Then
        assertTrue(reviewSession.isInterrupted)
    }

    @Test
    fun `GIVEN an open paywall WHEN it closes THEN the visit stays interrupted`() = runTest {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(paywall))
        runCurrent()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertTrue(reviewSession.isInterrupted)
    }

    @Test
    fun `GIVEN a calm visit WHEN an ordinary screen opens THEN the visit is not interrupted`() = runTest {
        // Given
        prepareScenario()

        // When
        appBackStack.execute(NavigationCommand.Navigate(ThemeNavRoute))
        runCurrent()

        // Then
        assertFalse(reviewSession.isInterrupted)
    }

    @Test
    fun `GIVEN a calm visit WHEN the person sees a failure THEN the visit is interrupted`() = runTest {
        // Given
        prepareScenario()

        // When
        trackedEventNames.onEventTracked(AnalyticsEventNames.LOGIN_FAILED)
        runCurrent()

        // Then
        assertTrue(reviewSession.isInterrupted)
    }

    @Test
    fun `GIVEN a calm visit WHEN a sync fails in the background THEN the visit is not interrupted`() = runTest {
        // Given
        prepareScenario()

        // When
        trackedEventNames.onEventTracked(AnalyticsEventNames.SYNC_FAILED)
        runCurrent()

        // Then
        assertFalse(reviewSession.isInterrupted)
    }

    @Test
    fun `GIVEN an interrupted visit WHEN coming back after 30 minutes THEN a calm visit starts`() = runTest {
        // Given
        prepareScenario()
        trackedEventNames.onEventTracked(AnalyticsEventNames.LOGIN_FAILED)
        runCurrent()

        // When
        leaveFor(timeAwayToEndVisit)

        // Then
        assertFalse(reviewSession.isInterrupted)
        assertEquals(now, reviewSession.startedAt)
    }

    @Test
    fun `GIVEN an interrupted visit WHEN coming back sooner than 30 minutes THEN it is still interrupted`() = runTest {
        // Given
        prepareScenario()
        trackedEventNames.onEventTracked(AnalyticsEventNames.LOGIN_FAILED)
        runCurrent()

        // When
        leaveFor(timeAwayToEndVisit - 1.minutes)

        // Then
        assertTrue(reviewSession.isInterrupted)
        assertEquals(OPENED_AT, reviewSession.startedAt)
    }

    @Test
    fun `GIVEN a request for a completed book that failed WHEN the visit goes on THEN still follows the moments`() =
        runTest {
            // Given
            prepareScenario(onRequest = { error("the preferences can't be read") })
            bookCompletionNotifier.onBookCompleted(BookId.GEN)
            runCurrent()

            // When
            bookCompletionNotifier.onBookCompleted(BookId.EXO)
            trackedEventNames.onEventTracked(AnalyticsEventNames.LOGIN_FAILED)
            runCurrent()

            // Then
            assertEquals(2, requests.size)
            assertTrue(reviewSession.isInterrupted)
            assertTrue(observing.isActive)
        }

    @Test
    fun `GIVEN a grace period that could not be recorded WHEN a book is completed THEN still asks for it`() = runTest {
        // Given
        prepareScenario(startReviewGracePeriod = { error("the preferences can't be written") })

        // When
        bookCompletionNotifier.onBookCompleted(BookId.GEN)
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.BOOK_COMPLETED), requests)
    }

    @Test
    fun `GIVEN finales are shown WHEN a book is completed THEN nothing is asked over its finale`() = runTest {
        // Given
        prepareScenario(areFinalesShown = true)

        // When
        bookCompletionNotifier.onBookCompleted(BookId.GEN)
        advanceTimeBy(1.days)

        // Then
        assertEquals(emptyList(), requests)
    }

    @Test
    fun `GIVEN a completed book with a finale WHEN the finale settles THEN asks once for the completed book`() =
        runTest {
            // Given
            prepareScenario(areFinalesShown = true)
            bookCompletionNotifier.onBookCompleted(BookId.GEN)
            runCurrent()

            // When
            bookFinales.settledBooks.emit(BookId.GEN)
            runCurrent()

            // Then
            assertEquals(listOf(ReviewTrigger.BOOK_COMPLETED), requests)
        }

    @Test
    fun `GIVEN a finale already asked for WHEN the finale of another book settles THEN asks again`() = runTest {
        // Given
        prepareScenario(areFinalesShown = true)
        bookFinales.settledBooks.emit(BookId.GEN)
        runCurrent()

        // When
        bookFinales.settledBooks.emit(BookId.EXO)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                ReviewTrigger.BOOK_COMPLETED,
                ReviewTrigger.BOOK_COMPLETED,
            ),
            actual = requests,
        )
    }

    // The flag of the finales answers after the app opens, so it is read when each book is completed.
    @Test
    fun `GIVEN finales start to show after the app opened WHEN a book is completed THEN nothing is asked`() = runTest {
        // Given
        prepareScenario()
        bookFinales.areShown.value = true

        // When
        bookCompletionNotifier.onBookCompleted(BookId.GEN)
        runCurrent()

        // Then
        assertEquals(emptyList(), requests)
    }

    @Test
    fun `GIVEN a request after a finale that failed WHEN another finale settles THEN still asks for it`() = runTest {
        // Given
        prepareScenario(
            areFinalesShown = true,
            onRequest = { error("the preferences can't be read") },
        )
        bookFinales.settledBooks.emit(BookId.GEN)
        runCurrent()

        // When
        bookFinales.settledBooks.emit(BookId.EXO)
        runCurrent()

        // Then
        assertEquals(2, requests.size)
        assertTrue(observing.isActive)
    }

    private fun TestScope.leaveFor(timeAway: Duration) {
        appForegroundStateHolder.onBackgrounded()
        runCurrent()
        now += timeAway.inWholeMilliseconds
        appForegroundStateHolder.onForegrounded()
        runCurrent()
    }

    private fun TestScope.prepareScenario(
        areFinalesShown: Boolean = false,
        timeToDecide: Duration = Duration.ZERO,
        startReviewGracePeriod: StartReviewGracePeriod = StartReviewGracePeriod { gracePeriodStarts++ },
        onRequest: () -> Unit = {},
    ) {
        appBackStack = AppBackStack()
        appForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() }
        trackedEventNames = TrackedEventNames()
        bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks(hasMarked = true))
        bookFinales = FakeBookFinales(areShown = areFinalesShown)
        reviewSession = ReviewSession { now }
        val observeReviewMoments = ObserveReviewMomentsUseCase(
            startReviewGracePeriod = startReviewGracePeriod,
            requestReviewIfNeeded = { trigger ->
                requests += trigger
                routesAtRequests += appBackStack.entries.value
                delay(timeToDecide)
                onRequest()
            },
            reviewSession = reviewSession,
            appForegroundStateHolder = appForegroundStateHolder,
            appBackStack = appBackStack,
            trackedEventNames = trackedEventNames,
            bookCompletionNotifier = bookCompletionNotifier,
            bookFinales = bookFinales,
        )
        observing = backgroundScope.launch { observeReviewMoments() }
        runCurrent()
    }

    private companion object {
        const val OPENED_AT = 1_000_000_000_000L
    }
}
