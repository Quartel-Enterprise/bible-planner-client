package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The chronological plan has two days: day 1 is Genesis 1 and 2, and day 2 is Genesis 3. The books plan has only
 * Genesis 3. Both start on January 1, which is today.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveTodayReadingDaysUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val firstDate = LocalDate.parse("2026-01-01")

    private lateinit var today: MutableStateFlow<LocalDate>
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var planRepository: FakePlanRepository
    private lateinit var emissions: List<List<TodayReadingDayModel>>
    private lateinit var todayEmissions: List<TodayReadingDayModel>

    @Test
    fun `GIVEN nothing read WHEN observing THEN emits the seven days with the first day due on all of them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            runCurrent()

            // Then
            assertEquals(
                List(7) { index ->
                    TodayReadingDayModel(
                        date = firstDate.plus(DatePeriod(days = index)),
                        reading = TodayReadingModel.Due(
                            // The plan ends on the second date, and its unread days stay late after it.
                            mode = if (index == 0) PlanMode.New else PlanMode.Behind,
                            day = PlanDayLocationModel(
                                weekNumber = 1,
                                dayNumber = 1,
                                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                            ),
                            dayIndex = 1,
                            totalDays = 2,
                            passages = listOf(genesisPassage(1..2)),
                            streakDays = 0,
                        ),
                        planProgress = 0.0,
                    )
                },
                emissions.single(),
            )
        }

    @Test
    fun `GIVEN a plan without a start date WHEN observing THEN emits its first unread day as due`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = null)

            // When
            runCurrent()

            // Then
            assertEquals(
                List(7) { 1 },
                emissions.single().map { day -> assertIs<TodayReadingModel.Due>(day.reading).dayIndex },
            )
        }

    @Test
    fun `GIVEN days being observed WHEN the day is read THEN emits them with the next day and the new progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            booksRepository.books.value = listOf(genesis(readChapters = setOf(1, 2)))
            runCurrent()

            // Then
            assertEquals(2, emissions.size)
            val day = emissions.last().first()
            assertEquals(2, assertIs<TodayReadingModel.UpToDate>(day.reading).nextDayIndex)
            assertEquals(0.5, day.planProgress)
        }

    @Test
    fun `GIVEN days being observed WHEN another plan is selected THEN emits the days of that plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)
            runCurrent()

            // Then
            assertEquals(2, emissions.size)
            val reading = assertIs<TodayReadingModel.Due>(emissions.last().first().reading)
            assertEquals(ReadingPlanType.BOOKS, reading.day.readingPlanType)
            assertEquals(listOf(genesisPassage(3..3)), reading.passages)
        }

    @Test
    fun `GIVEN days being observed WHEN the start date changes THEN emits them by the new dates`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            planRepository.startDate.value = LocalDate.parse("2025-12-31")
            runCurrent()

            // Then
            assertEquals(
                listOf(PlanMode.New, PlanMode.Behind),
                emissions.map { days -> assertIs<TodayReadingModel.Due>(days.first().reading).mode },
            )
        }

    @Test
    fun `GIVEN days being observed WHEN the date changes THEN emits the seven days from the new date on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            today.value = LocalDate.parse("2026-01-02")
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "2026-01-01" to "2026-01-07",
                    "2026-01-02" to "2026-01-08",
                ),
                emissions.map { days -> days.first().date.toString() to days.last().date.toString() },
            )
        }

    @Test
    fun `GIVEN days being observed WHEN only part of a passage is read THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            booksRepository.books.value = listOf(genesis(readChapters = setOf(1)))
            runCurrent()

            // Then
            assertEquals(1, emissions.size)
        }

    @Test
    fun `GIVEN today alone being observed WHEN its day is read THEN emits the first of the seven days each time`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            booksRepository.books.value = listOf(genesis(readChapters = setOf(1, 2)))
            runCurrent()

            // Then
            assertEquals(2, todayEmissions.size)
            assertEquals(emissions.map { days -> days.first() }, todayEmissions)
        }

    private fun genesis(readChapters: Set<Int>): BookDataModel = BookDataModel(
        id = BookId.GEN,
        chapters = (1..3).map { number ->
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

    private fun genesisPassage(chapterNumbers: IntRange): PassageModel = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = chapterNumbers,
    )

    private fun TestScope.prepareScenario(startDate: LocalDate? = firstDate) {
        today = MutableStateFlow(firstDate)
        booksRepository = FakeBooksRepository(listOf(genesis(readChapters = emptySet())))
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(1..2, 3..3),
                ReadingPlanType.BOOKS to listOf(3..3),
            ).mapValues { (_, chaptersOfDays) ->
                listOf(
                    week(
                        number = 1,
                        days = chaptersOfDays.mapIndexed { index, chapterNumbers ->
                            planDay(
                                number = index + 1,
                                passages = listOf(genesisPassage(chapterNumbers)),
                            )
                        },
                    ),
                )
            },
            startDate = startDate,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val resolvePlanStatus = ResolvePlanStatusUseCase()
        val observeSelectedPlan = ObserveSelectedPlanUseCase(
            planRepository = planRepository,
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = planRepository,
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { today },
                scoringDispatcher = testDispatcher,
            ),
            resolvePlanStatus = resolvePlanStatus,
            getToday = { today.value },
        )
        val todayReadingDaysMapper = TodayReadingDaysMapper(
            resolvePlanStatus = resolvePlanStatus,
            getToday = { today.value },
        )
        val observeTodayReadingDays = ObserveTodayReadingDaysUseCase(
            observeSelectedPlan = observeSelectedPlan,
            todayReadingDaysMapper = todayReadingDaysMapper,
        )
        val observeTodayReading = ObserveTodayReadingUseCase(
            observeSelectedPlan = observeSelectedPlan,
            todayReadingDaysMapper = todayReadingDaysMapper,
        )
        emissions = mutableListOf<List<TodayReadingDayModel>>().also { collected ->
            backgroundScope.launch { observeTodayReadingDays().collect(collected::add) }
        }
        todayEmissions = mutableListOf<TodayReadingDayModel>().also { collected ->
            backgroundScope.launch { observeTodayReading().collect(collected::add) }
        }
    }
}
