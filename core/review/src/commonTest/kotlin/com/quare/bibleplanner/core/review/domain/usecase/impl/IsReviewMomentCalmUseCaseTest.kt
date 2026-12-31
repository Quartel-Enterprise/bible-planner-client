package com.quare.bibleplanner.core.review.domain.usecase.impl

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.covers.testing.FakeBookFinales
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.review.domain.DayCelebration
import com.quare.bibleplanner.core.review.domain.ReviewSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class IsReviewMomentCalmUseCaseTest {
    private val settleTime = 2.seconds
    private val duringTheWait = 1.seconds
    private val slowCheckTime = 10.seconds
    private val reader = ReadNavRoute(
        bookId = "GEN",
        chapterNumber = 1,
        isChapterRead = true,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val shownRoutes = listOf(
        MainNavRoute,
        reader,
    )
    private val completedDay = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 3,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private lateinit var appBackStack: AppBackStack
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder
    private lateinit var reviewSession: ReviewSession
    private lateinit var dayCelebration: DayCelebration
    private lateinit var bookFinales: FakeBookFinales
    private lateinit var updatePromptPreferences: UpdatePromptPreferences
    private lateinit var isReviewMomentCalm: IsReviewMomentCalmUseCase

    @Test
    fun `GIVEN nothing in the way WHEN the person stays on the same screens THEN it is calm after 2 seconds`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val isCalm = isReviewMomentCalm(shownRoutes)

            // Then
            assertTrue(isCalm)
            assertEquals(settleTime, currentTime.milliseconds)
        }

    @Test
    fun `GIVEN the wait has started WHEN another screen opens THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        appBackStack.execute(NavigationCommand.Navigate(ThemeNavRoute))

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the wait has started WHEN the screen closes THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        appBackStack.navigateBack()

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the person already moved on WHEN the achievement is decided THEN it is not calm`() = runTest {
        // Given
        prepareScenario(
            currentRoutes = listOf(
                MainNavRoute,
                ThemeNavRoute,
            ),
        )

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN the wait has started WHEN the person leaves the app THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        appForegroundStateHolder.onBackgrounded()

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the person left the app during the wait WHEN they are back before it ends THEN it is not calm`() =
        runTest {
            // Given
            prepareScenario()
            val isCalm = async { isReviewMomentCalm(shownRoutes) }
            advanceTimeBy(duringTheWait)
            appForegroundStateHolder.onBackgrounded()
            advanceTimeBy(duringTheWait / 2)

            // When
            appForegroundStateHolder.onForegrounded()

            // Then
            assertFalse(isCalm.await())
        }

    @Test
    fun `GIVEN the celebration of the day is open WHEN deciding THEN it is not calm`() = runTest {
        // Given
        val routesWithCelebration = shownRoutes + DayReadingCompleteNavRoute(
            dayNumber = 1,
            weekNumber = 1,
            readingPlanType = "CHRONOLOGICAL",
        )
        prepareScenario(currentRoutes = routesWithCelebration)

        // When
        val isCalm = isReviewMomentCalm(routesWithCelebration)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN a login nudge on screen WHEN deciding THEN it is not calm`() = runTest {
        // Given
        val routesWithNudge = shownRoutes + LoginSyncNudgeNavRoute
        prepareScenario(currentRoutes = routesWithNudge)

        // When
        val isCalm = isReviewMomentCalm(routesWithNudge)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN the visit was interrupted WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        reviewSession.onInterrupted()

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN the wait has started WHEN something gets in the way THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        reviewSession.onInterrupted()

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN an update prompt since the visit began WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario(lastPromptedAt = VISIT_STARTED_AT + 1)

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN an update prompt right as the visit began WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario(lastPromptedAt = VISIT_STARTED_AT)

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN an update prompt from an earlier visit WHEN deciding THEN it is calm`() = runTest {
        // Given
        prepareScenario(lastPromptedAt = VISIT_STARTED_AT - 1)

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertTrue(isCalm)
    }

    @Test
    fun `GIVEN the wait has started WHEN an update prompt is recorded THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        updatePromptPreferences.setLastPromptedAt(VISIT_STARTED_AT + 1)

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN an update available WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario(checkForUpdate = { UpdateAvailability.Available(versionName = "2.18.0") })

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN an update already downloaded WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario(checkForUpdate = { UpdateAvailability.Downloaded })

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN an update check that failed WHEN deciding THEN it is calm`() = runTest {
        // Given
        prepareScenario(checkForUpdate = { UpdateAvailability.CheckFailed })

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertTrue(isCalm)
    }

    @Test
    fun `GIVEN a slow check that finds an update WHEN deciding THEN waits for the answer and is not calm`() = runTest {
        // Given
        prepareScenario(
            checkForUpdate = {
                delay(slowCheckTime)
                UpdateAvailability.Available(versionName = "2.18.0")
            },
        )

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN a slow check that finds no update WHEN deciding THEN it is calm only once the answer is known`() =
        runTest {
            // Given
            prepareScenario(checkForUpdate = ::answerSlowlyWithNoUpdate)

            // When
            val isCalm = isReviewMomentCalm(shownRoutes)

            // Then
            assertTrue(isCalm)
            assertEquals(slowCheckTime, currentTime.milliseconds)
        }

    @Test
    fun `GIVEN a slow update check past the 2 seconds WHEN the person moves on THEN it is not calm`() = runTest {
        // Given
        prepareScenario(checkForUpdate = ::answerSlowlyWithNoUpdate)
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(settleTime + duringTheWait)

        // When
        appBackStack.navigateBack()

        // Then
        assertFalse(isCalm.await())
    }

    private suspend fun answerSlowlyWithNoUpdate(): UpdateAvailability {
        delay(slowCheckTime)
        return UpdateAvailability.NotAvailable
    }

    @Test
    fun `GIVEN an update check that never answers WHEN the person moves on THEN gives up at once`() = runTest {
        // Given
        prepareScenario(checkForUpdate = { awaitCancellation() })
        val isCalm = async { isReviewMomentCalm(appBackStack.entries.value) }
        runCurrent()

        // When
        appForegroundStateHolder.onBackgrounded()
        runCurrent()

        // Then
        assertTrue(isCalm.isCompleted)
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the banner of the day on screen WHEN waiting for a calm moment THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        dayCelebration.onShown(completedDay)

        // When
        val isCalm = isReviewMomentCalm(appBackStack.entries.value)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN the banner of the day appears during the wait WHEN it ends THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(appBackStack.entries.value) }
        runCurrent()

        // When
        dayCelebration.onShown(completedDay)

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the banner of the day was closed WHEN waiting for a calm moment THEN it is calm`() = runTest {
        // Given
        prepareScenario()
        dayCelebration.onShown(completedDay)
        dayCelebration.onClosed(completedDay)

        // When
        val isCalm = isReviewMomentCalm(appBackStack.entries.value)

        // Then
        assertTrue(isCalm)
    }

    @Test
    fun `GIVEN the banner of the day in a reader another screen covers WHEN deciding THEN it is calm`() = runTest {
        // Given
        val coveringRoutes = shownRoutes + ThemeNavRoute
        prepareScenario(currentRoutes = coveringRoutes)
        dayCelebration.onShown(completedDay)

        // When
        val isCalm = isReviewMomentCalm(coveringRoutes)

        // Then
        assertTrue(isCalm)
    }

    @Test
    fun `GIVEN the finale of a book is presenting WHEN deciding THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        bookFinales.isPresenting = true

        // When
        val isCalm = isReviewMomentCalm(shownRoutes)

        // Then
        assertFalse(isCalm)
    }

    // Unlike the banner of the day, which only counts while its reader is on top.
    @Test
    fun `GIVEN a finale presenting away from the reader WHEN deciding THEN it is not calm`() = runTest {
        // Given
        val routesWithoutReader = listOf(MainNavRoute)
        prepareScenario(currentRoutes = routesWithoutReader)
        bookFinales.isPresenting = true

        // When
        val isCalm = isReviewMomentCalm(routesWithoutReader)

        // Then
        assertFalse(isCalm)
    }

    @Test
    fun `GIVEN the wait has started WHEN the finale of a book starts THEN it is not calm`() = runTest {
        // Given
        prepareScenario()
        val isCalm = async { isReviewMomentCalm(shownRoutes) }
        advanceTimeBy(duringTheWait)

        // When
        bookFinales.isPresenting = true

        // Then
        assertFalse(isCalm.await())
    }

    @Test
    fun `GIVEN the sheet of a finale is open WHEN deciding THEN it is not calm`() = runTest {
        // Given
        val routesWithFinale = shownRoutes + BookFinaleNavRoute(bookId = "GEN")
        prepareScenario(currentRoutes = routesWithFinale)

        // When
        val isCalm = isReviewMomentCalm(routesWithFinale)

        // Then
        assertFalse(isCalm)
    }

    private fun prepareScenario(
        currentRoutes: List<NavKey> = shownRoutes,
        lastPromptedAt: Long? = null,
        checkForUpdate: CheckForUpdate = CheckForUpdate { UpdateAvailability.NotAvailable },
    ) {
        appBackStack = AppBackStack().apply { restore(currentRoutes) }
        appForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() }
        reviewSession = ReviewSession { VISIT_STARTED_AT }
        updatePromptPreferences = FakeUpdatePromptPreferences(lastPromptedAt)
        dayCelebration = DayCelebration()
        bookFinales = FakeBookFinales(areShown = true)
        isReviewMomentCalm = IsReviewMomentCalmUseCase(
            appBackStack = appBackStack,
            appForegroundStateHolder = appForegroundStateHolder,
            reviewSession = reviewSession,
            dayCelebration = dayCelebration,
            bookFinales = bookFinales,
            updatePromptPreferences = updatePromptPreferences,
            checkForUpdate = checkForUpdate,
        )
    }

    private companion object {
        const val VISIT_STARTED_AT = 1_000_000_000_000L
    }
}

private class FakeUpdatePromptPreferences(
    private var lastPromptedAt: Long?,
) : UpdatePromptPreferences {
    override suspend fun getLastPromptedAt(): Long? = lastPromptedAt

    override suspend fun setLastPromptedAt(timestamp: Long) {
        lastPromptedAt = timestamp
    }
}
