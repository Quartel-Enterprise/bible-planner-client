package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.fake.book
import com.quare.bibleplanner.core.readingreminder.fake.day
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/*
 * Each plan has two weeks of seven days, from December 1 to 14, 2026 unless the test says otherwise. Day N of the
 * chronological plan reads chapter N of Genesis and of Exodus; day N of the books plan, chapter N of Leviticus.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveUnreadReadingRemindersUseCaseTest {
    private val planDays = 1..14
    private lateinit var planRepository: FakePlanRepository
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var useCase: ObserveUnreadReadingRemindersUseCase

    @Test
    fun `GIVEN nothing read WHEN observing THEN has every day of the plan with the date it is planned for`() = runTest {
        // Given
        prepareScenario()

        // When
        val reminders = useCase().first()

        // Then
        assertEquals(
            planDays.map { planDay -> december(planDay) to planDay },
            reminders.map { planned -> planned.date to planned.reminder.dayIndex },
        )
    }

    @Test
    fun `GIVEN only one unread day WHEN observing THEN tells where it is and what to read`() = runTest {
        // Given
        prepareScenario(readChapters = planDays - 9)

        // When
        val reminders = useCase().first()

        // Then
        assertEquals(
            listOf(
                PlannedReadingReminderModel(
                    date = december(9),
                    reminder = ReadingReminderModel(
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
                        message = ReadingReminderMessage.KeepStreak(days = 8),
                    ),
                ),
            ),
            reminders,
        )
    }

    @Test
    fun `GIVEN a partly read day WHEN observing THEN it is still there with all its passages`() = runTest {
        // Given
        prepareScenario(
            readChapters = planDays - 9,
            readGenesisChapters = planDays.toList(),
        )

        // When
        val reminders = useCase().first()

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
            reminders.single().reminder.passages,
        )
    }

    @Test
    fun `GIVEN a plan without a start date WHEN observing THEN there is none`() = runTest {
        // Given
        prepareScenario(startDate = null)

        // When
        val reminders = useCase().first()

        // Then
        assertEquals(emptyList(), reminders)
    }

    @Test
    fun `GIVEN a plan that ended long ago WHEN observing THEN still has its unread days`() = runTest {
        // Given
        prepareScenario(
            today = LocalDate(
                year = 2027,
                month = 6,
                day = 1,
            ),
        )

        // When
        val reminders = useCase().first()

        // Then
        assertEquals(planDays.map(::december), reminders.dates())
    }

    @Test
    fun `GIVEN the reminders followed WHEN a day is read THEN it drops out`() = runTest {
        // Given
        prepareScenario()
        val followed = follow()

        // When
        booksRepository.books.value = booksWith(readChapters = listOf(9))
        runCurrent()

        // Then
        assertEquals((planDays - 9).map(::december), followed.last().dates())
    }

    @Test
    fun `GIVEN the reminders followed and a read day WHEN it is unmarked THEN it comes back`() = runTest {
        // Given
        prepareScenario(readChapters = listOf(9))
        val followed = follow()

        // When
        booksRepository.books.value = booksWith(readChapters = emptyList())
        runCurrent()

        // Then
        assertEquals(planDays.map(::december), followed.last().dates())
    }

    @Test
    fun `GIVEN the reminders followed WHEN the start date changes THEN every day gets its new date`() = runTest {
        // Given
        prepareScenario()
        val followed = follow()

        // When
        planRepository.startDate.value = december(5)
        runCurrent()

        // Then
        assertEquals((5..18).map(::december), followed.last().dates())
    }

    @Test
    fun `GIVEN the reminders followed WHEN another plan is selected THEN has the days of that plan`() = runTest {
        // Given
        prepareScenario(readChapters = listOf(1, 2, 3))
        val followed = follow()

        // When
        planRepository.selectedReadingPlan.value = ReadingPlanType.BOOKS
        runCurrent()

        // Then
        val reminders = followed.last()
        assertEquals(planDays.map(::december), reminders.dates())
        assertEquals(
            ReadingReminderModel(
                location = PlanDayLocationModel(
                    weekNumber = 1,
                    dayNumber = 1,
                    readingPlanType = ReadingPlanType.BOOKS,
                ),
                passages = listOf(
                    passage(
                        bookId = BookId.LEV,
                        chapterNumbers = listOf(1),
                    ),
                ),
                dayIndex = 1,
                totalDays = 14,
                message = ReadingReminderMessage.Today,
            ),
            reminders.first().reminder,
        )
    }

    private fun TestScope.follow(): List<List<PlannedReadingReminderModel>> {
        val followed = mutableListOf<List<PlannedReadingReminderModel>>()
        backgroundScope.launch { useCase().collect(followed::add) }
        runCurrent()
        return followed
    }

    private fun List<PlannedReadingReminderModel>.dates(): List<LocalDate> = map { planned -> planned.date }

    private fun december(day: Int): LocalDate = LocalDate(
        year = 2026,
        month = 12,
        day = day,
    )

    private fun weeksReading(vararg bookIds: BookId): List<WeekPlanModel> = planDays
        .map { planDay ->
            day(
                number = (planDay - 1) % WEEK_DAYS + 1,
                passages = bookIds.map { bookId ->
                    passage(
                        bookId = bookId,
                        chapterNumbers = listOf(planDay),
                    )
                },
            )
        }.chunked(WEEK_DAYS)
        .mapIndexed { index, days ->
            WeekPlanModel(
                number = index + 1,
                days = days,
            )
        }

    private fun booksWith(
        readChapters: List<Int>,
        readGenesisChapters: List<Int> = readChapters,
    ): List<BookDataModel> = mapOf(
        BookId.GEN to readGenesisChapters,
        BookId.EXO to readChapters,
        BookId.LEV to emptyList(),
    ).map { (bookId, chapters) ->
        book(
            bookId = bookId,
            chapterCount = planDays.last,
            readChapters = chapters.toSet(),
        )
    }

    private fun TestScope.prepareScenario(
        startDate: LocalDate? = december(1),
        today: LocalDate = december(9),
        readChapters: List<Int> = emptyList(),
        readGenesisChapters: List<Int> = readChapters,
    ) {
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to weeksReading(BookId.GEN, BookId.EXO),
                ReadingPlanType.BOOKS to weeksReading(BookId.LEV),
            ),
            startDate = startDate,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        booksRepository = FakeBooksRepository(
            booksWith(
                readChapters = readChapters,
                readGenesisChapters = readGenesisChapters,
            ),
        )
        useCase = ObserveUnreadReadingRemindersUseCase(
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
            mappingDispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val WEEK_DAYS = 7
    }
}
