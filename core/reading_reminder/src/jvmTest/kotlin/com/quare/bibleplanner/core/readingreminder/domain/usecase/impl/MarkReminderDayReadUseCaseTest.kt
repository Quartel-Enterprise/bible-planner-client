package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.TrackReadingCompletionEventsUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.readingreminder.fake.day
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The plan has two days: the first reads Genesis 1 and 2, the second, which is today, Genesis 3 and 4.
internal class MarkReminderDayReadUseCaseTest {
    private val startDate = LocalDate(
        year = 2026,
        month = 12,
        day = 9,
    )
    private val today = LocalDate(
        year = 2026,
        month = 12,
        day = 10,
    )
    private val yesterdayLocation = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 1,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val missingLocation = PlanDayLocationModel(
        weekNumber = 9,
        dayNumber = 1,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val planWeek = WeekPlanModel(
        number = 1,
        days = listOf(
            day(
                number = 1,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumbers = listOf(1, 2),
                    ),
                ),
            ),
            day(
                number = 2,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumbers = listOf(3, 4),
                    ),
                ),
            ),
        ),
    )
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var useCase: MarkReminderDayReadUseCase
    private lateinit var marksOutsideApp: MutableList<Set<Int>>

    @Test
    fun `GIVEN the notification of yesterday WHEN marking it as read THEN reads that day and not today`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptyList())

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), getReadChapters())
        assertEquals(setOf(yesterdayLocation), dayRepository.readTimestamps.value.keys)
    }

    @Test
    fun `GIVEN a partly read day WHEN marking it as read THEN reads the rest of it`() = runTest {
        // Given
        prepareScenario(initialReadChapters = listOf(1))

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), getReadChapters())
    }

    @Test
    fun `GIVEN a day already read in the app WHEN marking it as read THEN it stays read`() = runTest {
        // Given
        prepareScenario(initialReadChapters = listOf(1, 2))

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), getReadChapters())
    }

    @Test
    fun `GIVEN the button pressed once WHEN pressing it again THEN the day stays read`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptyList())
        useCase(yesterdayLocation)

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), getReadChapters())
    }

    @Test
    fun `GIVEN an unread day WHEN marking it as read THEN tracks the toggle with the reminder as its source`() =
        runTest {
            // Given
            prepareScenario(initialReadChapters = emptyList())

            // When
            useCase(yesterdayLocation)

            // Then
            assertEquals(
                listOf(
                    "day_read_toggled" to mapOf<String, Any>(
                        "plan_type" to "chronological",
                        "week_number" to 1,
                        "day_number" to 1,
                        "is_read" to true,
                        "source" to "reading_reminder",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a day that no longer exists WHEN marking it as read THEN marks nothing`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptyList())

        // When
        useCase(missingLocation)

        // Then
        assertTrue(getReadChapters().isEmpty())
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
    }

    // What was read by the time the mark made outside the app ended: everything the reminder marks.
    @Test
    fun `GIVEN an unread day WHEN marking it as read THEN marks it as something done outside the app`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptyList())

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(listOf(setOf(1, 2)), marksOutsideApp)
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private suspend fun getReadChapters(): Set<Int> = database.booksRepository
        .getBooks()
        .single()
        .chapters
        .filter { chapter -> chapter.isRead }
        .map { chapter -> chapter.number }
        .toSet()

    private suspend fun TestScope.prepareScenario(initialReadChapters: List<Int>) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        marksOutsideApp = mutableListOf()
        database = InMemoryBibleDatabase(dispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = List(CHAPTER_COUNT) { 2 },
        )
        val updatePassageReadStatus = database.updatePassageReadStatus(
            currentTimestampProvider = { NOW },
            trackEvent = { _, _ -> },
        )
        if (initialReadChapters.isNotEmpty()) {
            updatePassageReadStatus(
                passage = passage(
                    bookId = BookId.GEN,
                    chapterNumbers = initialReadChapters,
                ),
                isRead = true,
            )
        }
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        useCase = MarkReminderDayReadUseCase(
            updateDayReadStatus = UpdateDayReadStatusUseCase(
                dayRepository = dayRepository,
                updatePassageReadStatus = updatePassageReadStatus,
                getPlansByWeekUseCase = GetPlansByWeekUseCase(
                    planRepository = FakePlanRepository(
                        plans = mapOf(ReadingPlanType.CHRONOLOGICAL to listOf(planWeek)),
                        startDate = startDate,
                        selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                    ),
                    booksRepository = database.booksRepository,
                    getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                    observeToday = { flowOf(today) },
                    scoringDispatcher = dispatcher,
                ),
                currentTimestampProvider = { NOW },
                trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase(trackEvent),
                updateLock = ReadStatusUpdateLock(),
            ),
            ownReadingMarks = RecordingOwnReadingMarks { marksOutsideApp += getReadChapters() },
            trackEvent = trackEvent,
        )
    }

    private companion object {
        const val CHAPTER_COUNT = 5
        const val NOW = 1_765_339_200_000L
    }
}

private class RecordingOwnReadingMarks(
    private val onMarkedOutsideApp: suspend () -> Unit,
) : OwnReadingMarks by FakeOwnReadingMarks() {
    override suspend fun markOutsideApp(mark: suspend () -> Unit) {
        mark()
        onMarkedOutsideApp()
    }
}
