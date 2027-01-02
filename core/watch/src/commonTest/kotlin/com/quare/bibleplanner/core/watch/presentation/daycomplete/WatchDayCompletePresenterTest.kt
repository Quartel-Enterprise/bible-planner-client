package com.quare.bibleplanner.core.watch.presentation.daycomplete

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.ClassifyDayTimingUseCase
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.fake.planStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchDayCompletePresenterTest {
    private val visibleDuration = 3.seconds
    private val today = LocalDate.parse("2026-01-10")
    private val passages = listOf(
        chaptersPassage(
            bookId = BookId.GEN,
            chapterNumbers = 1..2,
        ),
    )

    private lateinit var planFlow: MutableStateFlow<SelectedPlanModel?>
    private lateinit var presenter: WatchDayCompletePresenter
    private lateinit var actions: List<WatchDayCompleteUiAction>

    @Test
    fun `GIVEN a day planned for today WHEN it is completed THEN shows it on time with its passages and streak`() =
        runTest {
            // Given
            prepareScenario(plannedReadDate = today)

            // When
            runCurrent()

            // Then
            assertEquals(loaded(DayTimingState.ON_TIME), presenter.uiState.value)
        }

    @Test
    fun `GIVEN a day planned for yesterday WHEN it is completed THEN shows it as overdue`() = runTest {
        // Given
        prepareScenario(plannedReadDate = LocalDate.parse("2026-01-09"))

        // When
        runCurrent()

        // Then
        assertEquals(loaded(DayTimingState.OVERDUE), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a day planned for tomorrow WHEN it is completed THEN shows it as early`() = runTest {
        // Given
        prepareScenario(plannedReadDate = LocalDate.parse("2026-01-11"))

        // When
        runCurrent()

        // Then
        assertEquals(loaded(DayTimingState.EARLY), presenter.uiState.value)
    }

    @Test
    fun `GIVEN the completed day on screen WHEN 3 seconds are about to pass THEN keeps it open`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        // Runs only what is scheduled before the end of the duration.
        advanceTimeBy(visibleDuration)

        // Then
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN the completed day on screen WHEN 3 seconds pass THEN asks to close once`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        advanceTimeBy(visibleDuration)
        runCurrent()

        // Then
        assertEquals(listOf<WatchDayCompleteUiAction>(WatchDayCompleteUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a day the plan does not have WHEN opening the screen THEN asks to close at once`() = runTest {
        // Given
        prepareScenario(dayNumber = 9)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchDayCompleteUiAction>(WatchDayCompleteUiAction.Close), actions)
        assertEquals(WatchDayCompleteUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a plan that takes long to load WHEN it arrives THEN the 3 seconds count from there`() = runTest {
        // Given
        prepareScenario()
        val plan = planFlow.value
        planFlow.value = null
        runCurrent()
        advanceTimeBy(1.minutes)

        // When
        planFlow.value = plan
        advanceTimeBy(visibleDuration)

        // Then
        assertEquals(loaded(DayTimingState.ON_TIME), presenter.uiState.value)
        assertTrue(actions.isEmpty())
    }

    private fun loaded(timing: DayTimingState): WatchDayCompleteUiState = WatchDayCompleteUiState.Loaded(
        timing = timing,
        passages = passages,
        streakDays = STREAK_DAYS,
    )

    private fun TestScope.prepareScenario(
        plannedReadDate: LocalDate = today,
        dayNumber: Int = 1,
    ) {
        planFlow = MutableStateFlow(
            SelectedPlanModel(
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                weeks = listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = passages,
                                plannedReadDate = plannedReadDate,
                            ),
                        ),
                    ),
                ),
                status = planStatus(
                    mode = PlanMode.CaughtUp,
                    nextDay = null,
                    totalDays = 1,
                    shownStreakDays = STREAK_DAYS,
                ),
            ),
        )
        presenter = WatchDayCompletePresenter(
            day = PlanDayLocationModel(
                weekNumber = 1,
                dayNumber = dayNumber,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            ),
            coroutineScope = backgroundScope,
            observeSelectedPlan = { planFlow.filterNotNull() },
            classifyDayTiming = ClassifyDayTimingUseCase(
                currentTimestampProvider = { 0L },
                localDateTimeProvider = { LocalDateTime.parse("2026-01-10T21:00") },
            ),
        )
        actions = mutableListOf<WatchDayCompleteUiAction>().also { collected ->
            backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }

    private companion object {
        const val STREAK_DAYS = 7
    }
}
