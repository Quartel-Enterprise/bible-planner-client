package com.quare.bibleplanner.feature.readingplan.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Milestone
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.OverallProgress
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Streak
import com.quare.bibleplanner.feature.readingplan.domain.usecase.GetPlanMotivationMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

internal class ObservePlansByWeekUseCaseTest {
    private val now = 1_750_000_000_000L
    private val localDateTimeProvider = LocalDateTimeProvider { timestamp ->
        Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.UTC)
    }
    private lateinit var observePlansByWeek: ObservePlansByWeekUseCase
    private lateinit var getPlanMotivationMessage: GetPlanMotivationMessage

    @Test
    fun `GIVEN days stored as read on seven days in a row WHEN observing THEN the plan shows the week streak`() =
        runTest {
            // Given
            prepareScenario(
                readChapters = (1..7).associateWith { null },
                storedTimestamps = (1..7).associateWith { dayNumber -> daysAgo(7 - dayNumber) },
            )

            // When
            val plans = observePlansByWeek().first()

            // Then
            assertEquals(Streak.Day7, getMessage(plans))
        }

    @Test
    fun `GIVEN days read chapter by chapter WHEN observing THEN their chapters date the streak`() = runTest {
        // Given
        prepareScenario(
            readChapters = (1..3).associateWith { dayNumber -> daysAgo(3 - dayNumber) },
            storedTimestamps = emptyMap(),
        )

        // When
        val plans = observePlansByWeek().first()

        // Then
        assertEquals(Streak.Day3, getMessage(plans))
    }

    @Test
    fun `GIVEN a book finished today WHEN observing THEN the plan shows the book milestone`() = runTest {
        // Given
        prepareScenario(
            readChapters = (1..CHAPTERS).associateWith { null },
            storedTimestamps = (1..CHAPTERS).associateWith { dayNumber -> daysAgo(CHAPTERS - dayNumber) },
            hasUnreadBooks = true,
        )

        // When
        val plans = observePlansByWeek().first()

        // Then
        assertEquals(Milestone.FirstBookCompleted, getMessage(plans))
    }

    @Test
    fun `GIVEN a stored date and a newer chapter date WHEN observing THEN the stored date wins`() = runTest {
        // Given
        prepareScenario(
            readChapters = mapOf(1 to now),
            storedTimestamps = mapOf(1 to daysAgo(5)),
        )

        // When
        val plans = observePlansByWeek().first()

        // Then
        assertEquals(daysAgo(5), plans.booksOrder.getDay(1).readTimestamp)
    }

    @Test
    fun `GIVEN a stored date of a day no longer read WHEN observing THEN the day has no date`() = runTest {
        // Given
        prepareScenario(
            readChapters = emptyMap(),
            storedTimestamps = mapOf(1 to now),
        )

        // When
        val plans = observePlansByWeek().first()

        // Then
        assertEquals(null, plans.booksOrder.getDay(1).readTimestamp)
    }

    @Test
    fun `GIVEN a date stored for one plan WHEN observing THEN the other plan keeps the chapter date`() = runTest {
        // Given
        prepareScenario(
            readChapters = mapOf(1 to now),
            storedTimestamps = mapOf(1 to daysAgo(5)),
        )

        // When
        val plans = observePlansByWeek().first()

        // Then
        assertEquals(now, plans.chronologicalOrder.getDay(1).readTimestamp)
    }

    @Test
    fun `GIVEN old chapters dated at once by the first sign in WHEN observing THEN they are not read today`() =
        runTest {
            // Given
            prepareScenario(
                readChapters = (1..CHAPTERS).associateWith { now },
                storedTimestamps = emptyMap(),
                hasUnreadBooks = true,
            )

            // When
            val plans = observePlansByWeek().first()

            // Then
            assertEquals(OverallProgress.Zero, getMessage(plans))
        }

    private fun daysAgo(count: Int): Long = (now.milliseconds - count.days).inWholeMilliseconds

    private fun getMessage(plans: PlansModel): Any = getPlanMotivationMessage(
        weeks = plans.booksOrder,
        bibleProgress = 0f,
    )

    private fun List<WeekPlanModel>.getDay(number: Int): DayModel = single().days.single { it.number == number }

    private fun createDay(
        number: Int,
        bookId: BookId,
    ): DayModel = day(
        number = number,
        passages = listOf(
            PassageModel(
                bookId = bookId,
                chapters = listOf(
                    ChapterModel(
                        number = number,
                        startVerse = null,
                        endVerse = null,
                        bookId = bookId,
                    ),
                ),
                isRead = false,
                chapterRanges = null,
            ),
        ),
    )

    /*
     * Day N of the plan reads Genesis N; `readChapters` maps the chapters read to when each was.
     */
    private fun prepareScenario(
        readChapters: Map<Int, Long?>,
        storedTimestamps: Map<Int, Long>,
        hasUnreadBooks: Boolean = false,
    ) {
        val genesisDays = (1..CHAPTERS).map { number ->
            createDay(
                number = number,
                bookId = BookId.GEN,
            )
        }
        val unreadDays = listOf(BookId.EXO, BookId.LEV).mapIndexed { index, bookId ->
            createDay(
                number = CHAPTERS + index + 1,
                bookId = bookId,
            )
        }
        val week = WeekPlanModel(
            number = 1,
            days = if (hasUnreadBooks) genesisDays + unreadDays else genesisDays,
        )
        val dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        dayRepository.readTimestamps.value = storedTimestamps.mapKeys { (dayNumber, _) ->
            PlanDayLocationModel(
                weekNumber = 1,
                dayNumber = dayNumber,
                readingPlanType = ReadingPlanType.BOOKS,
            )
        }
        observePlansByWeek = ObservePlansByWeekUseCase(
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = FakePlanRepository(
                    plans = ReadingPlanType.entries.associateWith { listOf(week) },
                    startDate = null,
                    selectedReadingPlan = ReadingPlanType.BOOKS,
                ),
                booksRepository = FakeBooksRepository(
                    listOf(
                        BookDataModel(
                            id = BookId.GEN,
                            chapters = (1..CHAPTERS).map { number ->
                                BookChapterModel(
                                    number = number,
                                    verses = emptyList(),
                                    isRead = number in readChapters,
                                    readUpdatedAt = readChapters[number],
                                )
                            },
                            isRead = false,
                            isFavorite = false,
                        ),
                    ),
                ),
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { flowOf(localDateTimeProvider.getLocalDateTime(now).date) },
            ),
            dayRepository = dayRepository,
        )
        getPlanMotivationMessage = GetPlanMotivationMessageUseCase(
            currentTimestampProvider = { now },
            localDateTimeProvider = localDateTimeProvider,
            resolveMilestoneMotivation = ResolveMilestoneMotivationUseCase(),
            resolveStreakMotivation = ResolveStreakMotivationUseCase(localDateTimeProvider),
            resolveDaySituationMotivation = ResolveDaySituationMotivationUseCase(),
            resolveOverallProgressMotivation = ResolveOverallProgressMotivationUseCase(),
        )
    }

    private companion object {
        const val CHAPTERS = 8
    }
}
