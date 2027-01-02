package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.date.ObserveTodayUseCase
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSelectedPlanUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val firstDayMorning = LocalDateTime.parse("2026-01-01T08:00")
    private val firstDayEvening = LocalDateTime.parse("2026-01-01T23:59")
    private val secondDay = LocalDateTime.parse("2026-01-02T00:00")

    private lateinit var now: LocalDateTime
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var planRepository: FakePlanRepository
    private lateinit var plans: List<SelectedPlanModel>

    @Test
    fun `GIVEN a selected plan WHEN observing THEN emits its weeks with their progress and its status`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                today = secondDay,
                readChapters = setOf(1),
            )

            // When
            runCurrent()

            // Then
            val plan = plans.single()
            assertEquals(ReadingPlanType.CHRONOLOGICAL, plan.readingPlanType)
            assertEquals(
                listOf(true, false),
                plan.weeks
                    .single()
                    .days
                    .map { day -> day.isRead },
            )
            assertEquals(PlanMode.OnTrack, plan.status.mode)
            assertEquals(2, plan.status.nextDay?.dayNumber)
            assertEquals(1, plan.status.readDays)
            assertEquals(2, plan.status.totalDays)
        }

    @Test
    fun `GIVEN a plan being observed WHEN another plan is selected THEN emits the other plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)
            runCurrent()

            // Then
            assertEquals(
                listOf(ReadingPlanType.CHRONOLOGICAL, ReadingPlanType.BOOKS),
                plans.map { plan -> plan.readingPlanType },
            )
            assertEquals(1, plans.last().status.totalDays)
            assertEquals(
                BookId.EXO,
                plans
                    .last()
                    .status.nextDay
                    ?.passages
                    ?.single()
                    ?.bookId,
            )
        }

    @Test
    fun `GIVEN a plan being observed WHEN a chapter is read THEN emits the new progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        booksRepository.books.value = listOf(genesis(readChapters = setOf(1)))
        runCurrent()

        // Then
        assertEquals(listOf(0, 1), plans.map { plan -> plan.status.readDays })
    }

    @Test
    fun `GIVEN the app left open WHEN the date changes THEN recomputes the plan with the new day as today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(today = firstDayEvening)
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // When
            now = secondDay
            advanceTimeBy(1.minutes)
            runCurrent()

            // Then
            assertEquals(listOf(1, 2), plans.map { plan -> plan.status.todayDay?.dayNumber })
            assertEquals(listOf(PlanMode.New, PlanMode.Behind), plans.map { plan -> plan.status.mode })
        }

    @Test
    fun `GIVEN the app in the background WHEN the date changes THEN emits nothing until it comes back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(today = firstDayEvening)
            runCurrent()

            // When
            now = secondDay
            advanceTimeBy(10.minutes)
            runCurrent()

            // Then
            assertEquals(1, plans.size)
        }

    @Test
    fun `GIVEN a watch that slept past midnight WHEN the app comes back THEN recomputes the plan at once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(today = firstDayEvening)
            runCurrent()

            // When
            now = secondDay
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // Then
            assertEquals(listOf(1, 2), plans.map { plan -> plan.status.todayDay?.dayNumber })
        }

    @Test
    fun `GIVEN the app left open WHEN minutes pass on the same day THEN emits nothing new`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // When
        now = firstDayEvening
        advanceTimeBy(10.minutes)
        runCurrent()

        // Then
        assertEquals(1, plans.size)
    }

    private fun genesis(readChapters: Set<Int>): BookDataModel = BookDataModel(
        id = BookId.GEN,
        chapters = (1..2).map { number ->
            BookChapterModel(
                number = number,
                verses = emptyList(),
                isRead = number in readChapters,
                readUpdatedAt = null,
            )
        },
        isRead = false,
        isFavorite = false,
    )

    private fun TestScope.prepareScenario(
        today: LocalDateTime = firstDayMorning,
        readChapters: Set<Int> = emptySet(),
    ) {
        now = today
        appForegroundStateHolder = AppForegroundStateHolder()
        booksRepository = FakeBooksRepository(listOf(genesis(readChapters)))
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(
                    week(
                        number = 1,
                        days = (1..2).map { number ->
                            planDay(
                                number = number,
                                passages = listOf(
                                    chaptersPassage(
                                        bookId = BookId.GEN,
                                        chapterNumbers = number..number,
                                    ),
                                ),
                            )
                        },
                    ),
                ),
                ReadingPlanType.BOOKS to listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = listOf(
                                    chaptersPassage(
                                        bookId = BookId.EXO,
                                        chapterNumbers = 1..1,
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            startDate = LocalDate.parse("2026-01-01"),
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val observeSelectedPlan = ObserveSelectedPlanUseCase(
            planRepository = planRepository,
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = planRepository,
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = ObserveTodayUseCase(
                    getToday = { now.date },
                    appForegroundStateHolder = appForegroundStateHolder,
                ),
                scoringDispatcher = testDispatcher,
            ),
            resolvePlanStatus = ResolvePlanStatusUseCase(),
            getToday = { now.date },
        )
        plans = mutableListOf<SelectedPlanModel>().also { collected ->
            backgroundScope.launch { observeSelectedPlan().collect(collected::add) }
        }
    }
}
