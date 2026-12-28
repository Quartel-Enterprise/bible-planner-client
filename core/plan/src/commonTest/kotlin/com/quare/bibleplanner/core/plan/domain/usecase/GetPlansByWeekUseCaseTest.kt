package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.fake.book
import com.quare.bibleplanner.core.plan.fake.bookChapter
import com.quare.bibleplanner.core.plan.fake.chapterPlan
import com.quare.bibleplanner.core.plan.fake.day
import com.quare.bibleplanner.core.plan.fake.passage
import com.quare.bibleplanner.core.plan.fake.week
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class GetPlansByWeekUseCaseTest {
    private val today = MutableStateFlow(LocalDate.parse("2026-01-10"))
    private val books = listOf(
        book(
            bookId = BookId.GEN,
            chapters = listOf(
                bookChapter(
                    number = 1,
                    verseCount = 5,
                    isRead = true,
                ),
                bookChapter(
                    number = 2,
                    verseCount = 4,
                    readVerses = setOf(1, 2),
                ),
                bookChapter(
                    number = 3,
                    verseCount = 3,
                ),
            ),
        ),
        book(
            bookId = BookId.OBA,
            chapters = listOf(
                bookChapter(
                    number = 1,
                    verseCount = 2,
                    isRead = true,
                ),
            ),
            isRead = true,
        ),
    )
    private val chronologicalWeek = week(
        number = 1,
        days = listOf(
            day(
                number = 1,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = 1,
                            ),
                        ),
                    ),
                ),
            ),
            day(
                number = 2,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = 2,
                                startVerse = 1,
                                endVerse = 2,
                            ),
                        ),
                    ),
                ),
            ),
            day(
                number = 3,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = 2,
                                startVerse = 2,
                            ),
                        ),
                    ),
                ),
            ),
            day(
                number = 4,
                passages = listOf(passage(bookId = BookId.OBA)),
            ),
            day(
                number = 5,
                passages = listOf(passage(bookId = BookId.EXO)),
            ),
            day(
                number = 6,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = 4,
                            ),
                        ),
                    ),
                ),
            ),
            day(
                number = 7,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = 3,
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )
    private val booksOrderWeek = week(
        number = 1,
        days = listOf(
            day(
                number = 1,
                passages = listOf(
                    passage(bookId = BookId.OBA),
                    passage(bookId = BookId.GEN),
                ),
            ),
        ),
    )

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var planRepository: FakePlanRepository
    private lateinit var useCase: GetPlansByWeekUseCase

    @Test
    fun `GIVEN reading progress WHEN scoring the plans THEN flags only the days whose passages are fully read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = null)

            // When
            val days = useCase()
                .first()
                .chronologicalOrder
                .single()
                .days

            // Then
            assertEquals(
                listOf(true, true, false, true, false, false, false),
                days.map(DayModel::isRead),
            )
            assertEquals(
                listOf(true, true, false, true, false, false, false),
                days.map { day -> day.passages.single().isRead },
            )
        }

    @Test
    fun `GIVEN reading progress WHEN scoring the plans THEN counts the planned and read verses of each day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = null)

            // When
            val days = useCase()
                .first()
                .chronologicalOrder
                .single()
                .days

            // Then
            assertEquals(listOf(5, 2, 3, 2, 0, 0, 3), days.map(DayModel::totalVerses))
            assertEquals(listOf(5, 2, 1, 2, 0, 0, 0), days.map(DayModel::readVerses))
        }

    @Test
    fun `GIVEN whole-book passages WHEN scoring the plans THEN counts every verse of those books`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = null)

            // When
            val day = useCase()
                .first()
                .booksOrder
                .single()
                .days
                .single()

            // Then
            assertEquals(14, day.totalVerses)
            assertEquals(9, day.readVerses)
            assertEquals(listOf(true, false), day.passages.map { it.isRead })
        }

    @Test
    fun `GIVEN no start date WHEN scoring the plans THEN leaves the days unscheduled`() = runTest(testDispatcher) {
        // Given
        prepareScenario(startDate = null)

        // When
        val days = useCase()
            .first()
            .chronologicalOrder
            .single()
            .days

        // Then
        assertEquals(List(7) { null }, days.map(DayModel::plannedReadDate))
        assertEquals(List(7) { false }, days.map(DayModel::isToday))
    }

    @Test
    fun `GIVEN a start date WHEN scoring one plan THEN schedules each day and flags the one due today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                startDate = LocalDate(
                    year = 2026,
                    month = 1,
                    day = 5,
                ),
            )

            // When
            val days = useCase(ReadingPlanType.CHRONOLOGICAL).first().single().days

            // Then
            assertEquals(
                (5..11).map { dayOfMonth ->
                    LocalDate(
                        year = 2026,
                        month = 1,
                        day = dayOfMonth,
                    )
                },
                days.map(DayModel::plannedReadDate),
            )
            assertEquals(6, days.single(DayModel::isToday).number)
        }

    @Test
    fun `GIVEN only the books order requested WHEN scoring one plan THEN returns only that plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = null)

            // When
            val weeks = useCase(ReadingPlanType.BOOKS).first()

            // Then
            assertEquals(1, weeks.single().days.size)
            assertNull(
                weeks
                    .single()
                    .days
                    .single()
                    .plannedReadDate,
            )
        }

    @Test
    fun `GIVEN a plan followed since another day WHEN its start date changes THEN flags the day due now`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(startDate = LocalDate.parse("2026-01-05"))
            val todayNumbers = collectTodayNumbers(ReadingPlanType.CHRONOLOGICAL)
            today.value = LocalDate.parse("2026-01-11")
            runCurrent()

            // When
            planRepository.startDate.value = LocalDate.parse("2026-01-06")
            runCurrent()

            // Then
            assertEquals(listOf<Int?>(6, 7, 6), todayNumbers)
        }

    @Test
    fun `GIVEN both plans followed WHEN the next day comes THEN each moves its today`() = runTest(testDispatcher) {
        // Given
        prepareScenario(startDate = LocalDate.parse("2026-01-10"))
        val plans = mutableListOf<PlansModel>()
        backgroundScope.launch { useCase().collect(plans::add) }
        runCurrent()

        // When
        today.value = LocalDate.parse("2026-01-11")
        runCurrent()

        // Then
        assertEquals(listOf<Int?>(1, 2), plans.map { plan -> plan.chronologicalOrder.findTodayNumber() })
        assertEquals(listOf(1, null), plans.map { plan -> plan.booksOrder.findTodayNumber() })
    }

    @Test
    fun `GIVEN the last day of the plan WHEN the next day comes THEN flags no day`() = runTest(testDispatcher) {
        // Given
        prepareScenario(startDate = LocalDate.parse("2026-01-04"))
        val todayNumbers = collectTodayNumbers(ReadingPlanType.CHRONOLOGICAL)

        // When
        today.value = LocalDate.parse("2026-01-11")
        runCurrent()

        // Then
        assertEquals(listOf(7, null), todayNumbers)
    }

    @Test
    fun `GIVEN no start date WHEN the next day comes THEN flags no day`() = runTest(testDispatcher) {
        // Given
        prepareScenario(startDate = null)
        val todayNumbers = collectTodayNumbers(ReadingPlanType.CHRONOLOGICAL)

        // When
        today.value = LocalDate.parse("2026-01-11")
        runCurrent()

        // Then
        assertEquals(listOf<Int?>(null, null), todayNumbers)
    }

    private fun TestScope.collectTodayNumbers(readingPlanType: ReadingPlanType): List<Int?> {
        val todayNumbers = mutableListOf<Int?>()
        backgroundScope.launch {
            useCase(readingPlanType).collect { weeks -> todayNumbers += weeks.findTodayNumber() }
        }
        runCurrent()
        return todayNumbers
    }

    private fun List<WeekPlanModel>.findTodayNumber(): Int? = flatMap(WeekPlanModel::days)
        .find(DayModel::isToday)
        ?.number

    private fun prepareScenario(startDate: LocalDate?) {
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(chronologicalWeek),
                ReadingPlanType.BOOKS to listOf(booksOrderWeek),
            ),
            startDate = startDate,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        useCase = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = FakeBooksRepository(books),
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            observeToday = { today },
            scoringDispatcher = testDispatcher,
        )
    }
}
