package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.fake.book
import com.quare.bibleplanner.core.readingreminder.fake.day
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

// Each plan has two weeks of seven days; day N of the whole plan reads chapter N of the plan's two books.
internal class GetTodayReadingReminderUseCaseTest {
    private val startDate = LocalDate(
        year = 2026,
        month = 12,
        day = 1,
    )
    private val dayNineDate = LocalDate(
        year = 2026,
        month = 12,
        day = 9,
    )
    private val dayFifteenDate = LocalDate(
        year = 2026,
        month = 12,
        day = 15,
    )
    private val dayBeforeStartDate = LocalDate(
        year = 2026,
        month = 11,
        day = 30,
    )
    private lateinit var useCase: GetTodayReadingReminderUseCase

    @Test
    fun `GIVEN an unread day today WHEN getting the reminder THEN tells where it is and what to read`() = runTest {
        // Given
        prepareScenario()

        // When
        val reminder = useCase()

        // Then
        assertEquals(
            ReadingReminderModel(
                location = PlanDayLocationModel(
                    weekNumber = 2,
                    dayNumber = 2,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                ),
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumbers = listOf(9),
                    ),
                    passage(
                        bookId = BookId.EXO,
                        chapterNumbers = listOf(9),
                    ),
                ),
                dayIndex = 9,
                totalDays = 14,
                message = ReadingReminderMessage.CatchUp,
            ),
            reminder,
        )
    }

    @Test
    fun `GIVEN the books plan selected WHEN getting the reminder THEN reminds of the reading of that plan`() = runTest {
        // Given
        prepareScenario(selectedReadingPlan = ReadingPlanType.BOOKS)

        // When
        val reminder = useCase()

        // Then
        assertEquals(
            ReadingReminderModel(
                location = PlanDayLocationModel(
                    weekNumber = 2,
                    dayNumber = 2,
                    readingPlanType = ReadingPlanType.BOOKS,
                ),
                passages = listOf(
                    passage(
                        bookId = BookId.LEV,
                        chapterNumbers = listOf(9),
                    ),
                    passage(
                        bookId = BookId.NUM,
                        chapterNumbers = listOf(9),
                    ),
                ),
                dayIndex = 9,
                totalDays = 14,
                message = ReadingReminderMessage.CatchUp,
            ),
            reminder,
        )
    }

    @Test
    fun `GIVEN a partly read day today WHEN getting the reminder THEN still reminds with all its passages`() = runTest {
        // Given
        prepareScenario(readGenesisChapters = setOf(9))

        // When
        val reminder = useCase()

        // Then
        assertEquals(
            listOf(
                passage(
                    bookId = BookId.GEN,
                    chapterNumbers = listOf(9),
                    isRead = true,
                ),
                passage(
                    bookId = BookId.EXO,
                    chapterNumbers = listOf(9),
                ),
            ),
            reminder?.passages,
        )
    }

    @Test
    fun `GIVEN a fully read day today and unread days around it WHEN getting the reminder THEN there is none`() =
        runTest {
            // Given
            prepareScenario(
                readGenesisChapters = setOf(9),
                readExodusChapters = setOf(9),
            )

            // When
            val reminder = useCase()

            // Then
            assertNull(reminder)
        }

    @Test
    fun `GIVEN a plan without a start date WHEN getting the reminder THEN there is none`() = runTest {
        // Given
        prepareScenario(planStartDate = null)

        // When
        val reminder = useCase()

        // Then
        assertNull(reminder)
    }

    @Test
    fun `GIVEN a plan that starts tomorrow WHEN getting the reminder THEN there is none`() = runTest {
        // Given
        prepareScenario(today = dayBeforeStartDate)

        // When
        val reminder = useCase()

        // Then
        assertNull(reminder)
    }

    @Test
    fun `GIVEN a plan that ended yesterday WHEN getting the reminder THEN there is none`() = runTest {
        // Given
        prepareScenario(today = dayFifteenDate)

        // When
        val reminder = useCase()

        // Then
        assertNull(reminder)
    }

    private fun weeksReading(bookIds: List<BookId>): List<WeekPlanModel> = (1..PLAN_DAYS)
        .chunked(WEEK_DAYS)
        .mapIndexed { weekIndex, planDays ->
            WeekPlanModel(
                number = weekIndex + 1,
                days = planDays.mapIndexed { dayIndex, planDay ->
                    day(
                        number = dayIndex + 1,
                        passages = bookIds.map { bookId ->
                            passage(
                                bookId = bookId,
                                chapterNumbers = listOf(planDay),
                            )
                        },
                    )
                },
            )
        }

    private fun TestScope.prepareScenario(
        today: LocalDate = dayNineDate,
        planStartDate: LocalDate? = startDate,
        selectedReadingPlan: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
        readGenesisChapters: Set<Int> = emptySet(),
        readExodusChapters: Set<Int> = emptySet(),
    ) {
        val planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to weeksReading(listOf(BookId.GEN, BookId.EXO)),
                ReadingPlanType.BOOKS to weeksReading(listOf(BookId.LEV, BookId.NUM)),
            ),
            startDate = planStartDate,
            selectedReadingPlan = selectedReadingPlan,
        )
        val readChaptersByBook = mapOf(
            BookId.GEN to readGenesisChapters,
            BookId.EXO to readExodusChapters,
            BookId.LEV to emptySet(),
            BookId.NUM to emptySet(),
        )
        val booksRepository = FakeBooksRepository(
            readChaptersByBook.map { (bookId, readChapters) ->
                book(
                    bookId = bookId,
                    chapterCount = PLAN_DAYS,
                    readChapters = readChapters,
                )
            },
        )
        useCase = GetTodayReadingReminderUseCase(
            planRepository = planRepository,
            booksRepository = booksRepository,
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = planRepository,
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { flowOf(today) },
                scoringDispatcher = StandardTestDispatcher(testScheduler),
            ),
            unreadReadingRemindersMapper = UnreadReadingRemindersMapper(
                localDateTimeProvider = { timestamp ->
                    Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.UTC)
                },
            ),
        )
    }

    private companion object {
        const val PLAN_DAYS = 14
        const val WEEK_DAYS = 7
    }
}
