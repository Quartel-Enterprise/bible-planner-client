package com.quare.bibleplanner.feature.read.presentation.daycompletion

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayCompletionReviewRequesterTest {
    private val timeUntilDayIsSaved = 1.seconds
    private val timeUntilMuchLaterDay = 1.days
    private val mainRoute: NavKey = MainNavRoute
    private val readRoute = ReadNavRoute(
        bookId = "GEN",
        chapterNumber = 3,
        isChapterRead = false,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val companionRoute = readRoute.toChapterStudyCompanion()
    private val openedChapterStudyRoute = companionRoute.copy(isCompanion = false)
    private val sheetRoute = DayReadingCompleteNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val dayStudyRoute = DayStudyNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val paywallRoute = PaywallNavRoute(PaywallEntrySource.DAY_STUDY)

    private lateinit var requester: DayCompletionReviewRequester
    private lateinit var appBackStack: AppBackStack
    private lateinit var readDaysCount: MutableStateFlow<Int>
    private lateinit var triggers: List<ReviewTrigger>

    @Test
    fun `GIVEN the sheet open WHEN time passes without closing it THEN asks nothing`() = runTest {
        // Given
        prepareScenario()
        openSheet()

        // When
        advanceTimeBy(timeUntilMuchLaterDay)

        // Then
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN the sheet open WHEN a back gesture pops it THEN asks for a review of the completed day`() = runTest {
        // Given
        prepareScenario()
        openSheet()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN the sheet not on the back stack yet WHEN it opens and closes THEN asks only after it closes`() =
        runTest {
            // Given
            prepareScenario()
            backgroundScope.launch { requester.requestAfterClosing(sheetRoute) }
            runCurrent()
            val triggersBeforeOpening = triggers.toList()

            // When
            appBackStack.execute(NavigationCommand.Navigate(sheetRoute))
            runCurrent()
            val triggersWhileOpen = triggers.toList()
            appBackStack.navigateBack()
            runCurrent()

            // Then
            assertTrue(triggersBeforeOpening.isEmpty())
            assertTrue(triggersWhileOpen.isEmpty())
            assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
        }

    @Test
    fun `GIVEN the study shown beside the reader WHEN the sheet closes THEN asks for a review`() = runTest {
        // Given
        prepareScenario(routesUnderCelebration = listOf(mainRoute, readRoute, companionRoute))
        openSheet()

        // When
        appBackStack.execute(NavigationCommand.Close(sheetRoute))
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN the sheet open WHEN going from it to the study of the day THEN asks nothing`() = runTest {
        // Given
        prepareScenario()
        openSheet()

        // When
        appBackStack.execute(NavigationCommand.NavigateReplacingTop(dayStudyRoute))
        runCurrent()

        // Then
        assertEquals(listOf(mainRoute, readRoute, dayStudyRoute), appBackStack.entries.value)
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN the study of the day opened from the sheet WHEN coming back to the reader THEN asks nothing`() =
        runTest {
            // Given
            prepareScenario()
            openSheet()
            appBackStack.execute(NavigationCommand.NavigateReplacingTop(dayStudyRoute))
            runCurrent()

            // When
            appBackStack.navigateBack()
            advanceTimeBy(timeUntilMuchLaterDay)

            // Then
            assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
            assertTrue(triggers.isEmpty())
        }

    @Test
    fun `GIVEN the sheet open WHEN leaving the reader with it THEN asks nothing`() = runTest {
        // Given
        prepareScenario()
        openSheet()

        // When
        appBackStack.restore(listOf(mainRoute))
        runCurrent()

        // Then
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN a paywall opened over the sheet WHEN the sheet closes under it THEN asks nothing`() = runTest {
        // Given
        prepareScenario()
        openSheet()
        appBackStack.execute(NavigationCommand.Navigate(paywallRoute))
        runCurrent()

        // When
        appBackStack.execute(NavigationCommand.Close(sheetRoute))
        runCurrent()

        // Then
        assertEquals(listOf(mainRoute, readRoute, paywallRoute), appBackStack.entries.value)
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN a paywall opened over the sheet WHEN going back to the sheet THEN asks nothing yet`() = runTest {
        // Given
        prepareScenario()
        openSheet()
        appBackStack.execute(NavigationCommand.Navigate(paywallRoute))
        runCurrent()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(mainRoute, readRoute, sheetRoute), appBackStack.entries.value)
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN the sheet closed WHEN going forward to it and closing it again THEN asks only once`() = runTest {
        // Given
        prepareScenario()
        openSheet()
        appBackStack.navigateBack()
        runCurrent()

        // When
        appBackStack.navigateForward()
        runCurrent()
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN the reader on top WHEN requesting with nothing to close THEN asks for a review`() = runTest {
        // Given
        prepareScenario()

        // When
        requester.request()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN a chapter study opened over the reader WHEN requesting THEN asks nothing`() = runTest {
        // Given
        prepareScenario(routesUnderCelebration = listOf(mainRoute, readRoute, openedChapterStudyRoute))

        // When
        requester.request()

        // Then
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN more than three completed days WHEN requesting THEN asks for a review`() = runTest {
        // Given
        prepareScenario(initialReadDays = 40)

        // When
        requester.request()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN the third day not saved yet WHEN it is saved a moment later THEN asks for a review`() = runTest {
        // Given
        prepareScenario(initialReadDays = 2)
        backgroundScope.launch { requester.request() }
        advanceTimeBy(timeUntilDayIsSaved)
        val triggersBeforeSaving = triggers.toList()

        // When
        readDaysCount.value = 3
        runCurrent()

        // Then
        assertTrue(triggersBeforeSaving.isEmpty())
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN the first day not saved yet WHEN it is saved a moment later THEN asks nothing`() = runTest {
        // Given
        prepareScenario(initialReadDays = 0)
        backgroundScope.launch { requester.request() }
        advanceTimeBy(timeUntilDayIsSaved)

        // When
        readDaysCount.value = 1
        advanceTimeBy(timeUntilMuchLaterDay)

        // Then
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `GIVEN the second day completed WHEN a much later day is the third THEN asks nothing for the second`() =
        runTest {
            // Given
            prepareScenario(initialReadDays = 2)
            backgroundScope.launch { requester.request() }
            advanceTimeBy(timeUntilMuchLaterDay)

            // When
            readDaysCount.value = 3
            runCurrent()

            // Then
            assertTrue(triggers.isEmpty())
        }

    @Test
    fun `GIVEN the third day not saved yet WHEN leaving the reader before it is saved THEN asks nothing`() = runTest {
        // Given
        prepareScenario(initialReadDays = 2)
        backgroundScope.launch { requester.request() }
        runCurrent()

        // When
        appBackStack.navigateBack()
        readDaysCount.value = 3
        advanceTimeBy(timeUntilMuchLaterDay)

        // Then
        assertTrue(triggers.isEmpty())
    }

    private fun TestScope.openSheet() {
        appBackStack.execute(NavigationCommand.Navigate(sheetRoute))
        backgroundScope.launch { requester.requestAfterClosing(sheetRoute) }
        runCurrent()
    }

    private fun prepareScenario(
        routesUnderCelebration: List<NavKey> = listOf(mainRoute, readRoute),
        initialReadDays: Int = 3,
    ) {
        val recordedTriggers = mutableListOf<ReviewTrigger>()
        triggers = recordedTriggers
        appBackStack = AppBackStack().apply { restore(routesUnderCelebration) }
        readDaysCount = MutableStateFlow(initialReadDays)
        requester = DayCompletionReviewRequester(
            appBackStack = appBackStack,
            observeReadDaysCount = { readDaysCount },
            requestReviewIfNeeded = { trigger -> recordedTriggers += trigger },
        )
    }
}
