package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatusUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.TrackReadingCompletionEventsUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Both plans have three days, each with the Genesis chapter of its number, and start on January 1. Everything below the
 * use case is the real thing, over an in-memory database.
 */
internal class MarkDueDayReadUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val firstDate = LocalDate.parse("2026-01-01")
    private val secondDate = LocalDate.parse("2026-01-02")

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var ownReadingMarks: FakeOwnReadingMarks
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    // The days already saved when each event was tracked.
    private lateinit var savedDaysWhenTracking: MutableList<List<PlanDayLocationModel>>
    private var isSaveFailing = false
    private lateinit var useCase: MarkDueDayReadUseCase

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN the day to read WHEN marking it THEN saves it as read and answers true`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val isMarked = mark(location(dayNumber = 1))

        // Then
        assertTrue(isMarked)
        assertEquals(listOf(location(dayNumber = 1)), savedDays())
        assertEquals(setOf(1), readChapters())
    }

    @Test
    fun `GIVEN the day to read WHEN marking it THEN tracks it with the given source once it is saved`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            mark(location(dayNumber = 1))

            // Then
            assertEquals(
                listOf(
                    markEvent(
                        dayNumber = 1,
                        planType = "chronological",
                    ),
                ),
                trackedEvents,
            )
            assertEquals(listOf(listOf(location(dayNumber = 1))), savedDaysWhenTracking)
        }

    @Test
    fun `GIVEN the books plan selected WHEN marking its day to read THEN marks and tracks it in that plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedReadingPlan = ReadingPlanType.BOOKS)
            val day = location(dayNumber = 1).copy(readingPlanType = ReadingPlanType.BOOKS)

            // When
            val isMarked = mark(day)

            // Then
            assertTrue(isMarked)
            assertEquals(listOf(day), savedDays())
            assertEquals(
                listOf(
                    markEvent(
                        dayNumber = 1,
                        planType = "books",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an overdue day WHEN marking it THEN marks that day`() = runTest(testDispatcher) {
        // Given
        prepareScenario(today = secondDate)

        // When
        val isMarked = mark(location(dayNumber = 1))

        // Then
        assertTrue(isMarked)
        assertEquals(listOf(location(dayNumber = 1)), savedDays())
    }

    @Test
    fun `GIVEN an overdue day WHEN marking the one planned for today THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(today = secondDate)

        // When
        val isMarked = mark(location(dayNumber = 2))

        // Then
        assertFalse(isMarked)
        assertNothingMarked()
    }

    @Test
    fun `GIVEN a plan without a start date WHEN marking its first unread day THEN marks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                startDate = null,
                readDays = 1,
            )

            // When
            val isMarked = mark(location(dayNumber = 2))

            // Then
            assertTrue(isMarked)
            assertEquals(listOf(location(dayNumber = 2)), savedDays())
        }

    @Test
    fun `GIVEN an old drawing of a day already read WHEN marking it THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            today = secondDate,
            readDays = 1,
        )

        // When
        val isMarked = mark(location(dayNumber = 1))

        // Then
        assertFalse(isMarked)
        assertNothingMarked()
    }

    @Test
    fun `GIVEN an old drawing of another plan WHEN marking its day THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selectedReadingPlan = ReadingPlanType.BOOKS)

        // When
        val isMarked = mark(location(dayNumber = 1))

        // Then
        assertFalse(isMarked)
        assertNothingMarked()
    }

    @Test
    fun `GIVEN the reading of today done WHEN marking the next day THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readDays = 1)

        // When
        val isMarked = mark(location(dayNumber = 2))

        // Then
        assertFalse(isMarked)
        assertNothingMarked()
    }

    @Test
    fun `GIVEN a finished plan WHEN marking its last day THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readDays = PLAN_DAYS)

        // When
        val isMarked = mark(location(dayNumber = PLAN_DAYS))

        // Then
        assertFalse(isMarked)
        assertNothingMarked()
    }

    // The next day is due too once the first is marked, so the second tap must not reach it either.
    @Test
    fun `GIVEN two days late WHEN two quick taps mark the first THEN only one marks and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(today = secondDate)

            // When
            val answers = List(2) {
                async { mark(location(dayNumber = 1)) }
            }.awaitAll()

            // Then
            assertEquals(listOf(true, false), answers)
            assertEquals(listOf(location(dayNumber = 1)), savedDays())
            assertEquals(1, trackedEvents.size)
        }

    @Test
    fun `GIVEN the day to read WHEN marking it THEN it is no mark to celebrate inside the app`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isMarked = mark(location(dayNumber = 1))

            // Then
            assertTrue(isMarked)
            assertFalse(ownReadingMarks.hasMarked)
        }

    @Test
    fun `GIVEN a save that fails WHEN marking the day THEN throws and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        isSaveFailing = true

        // When
        val result = runCatching { mark(location(dayNumber = 1)) }

        // Then
        assertEquals(SAVE_ERROR, assertIs<IllegalStateException>(result.exceptionOrNull()).message)
        assertNothingMarked()
    }

    @Test
    fun `GIVEN a save that failed WHEN tapping again THEN marks and tracks the day`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        isSaveFailing = true
        runCatching { mark(location(dayNumber = 1)) }
        isSaveFailing = false

        // When
        val isMarked = mark(location(dayNumber = 1))

        // Then
        assertTrue(isMarked)
        assertEquals(listOf(location(dayNumber = 1)), savedDays())
        assertEquals(1, trackedEvents.size)
    }

    private suspend fun mark(day: PlanDayLocationModel): Boolean = useCase(
        day = day,
        source = SOURCE,
    )

    private fun assertNothingMarked() {
        assertTrue(savedDays().isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun savedDays(): List<PlanDayLocationModel> = dayRepository.readStatusUpdates
        .filter { update -> update.isRead }
        .map { update ->
            PlanDayLocationModel(
                weekNumber = update.weekNumber,
                dayNumber = update.dayNumber,
                readingPlanType = update.readingPlanType,
            )
        }

    private suspend fun readChapters(): Set<Int> = database.booksRepository
        .getBooks()
        .single()
        .chapters
        .filter { chapter -> chapter.isRead }
        .map { chapter -> chapter.number }
        .toSet()

    private fun location(dayNumber: Int): PlanDayLocationModel = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = dayNumber,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    private fun markEvent(
        dayNumber: Int,
        planType: String,
    ): Pair<String, Map<String, Any>> = "day_read_toggled" to mapOf(
        "plan_type" to planType,
        "week_number" to 1,
        "day_number" to dayNumber,
        "is_read" to true,
        "source" to SOURCE,
    )

    private fun passagesOf(dayNumber: Int): List<PassageModel> = listOf(
        chaptersPassage(
            bookId = BookId.GEN,
            chapterNumbers = dayNumber..dayNumber,
        ),
    )

    private suspend fun prepareScenario(
        today: LocalDate = firstDate,
        startDate: LocalDate? = firstDate,
        readDays: Int = 0,
        selectedReadingPlan: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = List(PLAN_DAYS) { 1 },
        )
        database
            .updatePassageReadStatus(
                currentTimestampProvider = { 0L },
                trackEvent = { _, _ -> },
            ).invoke(
                passages = (1..readDays).flatMap(::passagesOf),
                isRead = true,
            )
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        ownReadingMarks = FakeOwnReadingMarks()
        trackedEvents = mutableListOf()
        savedDaysWhenTracking = mutableListOf()
        val weeks = listOf(
            week(
                number = 1,
                days = (1..PLAN_DAYS).map { number ->
                    planDay(
                        number = number,
                        passages = passagesOf(number),
                    )
                },
            ),
        )
        val planRepository = FakePlanRepository(
            plans = ReadingPlanType.entries.associateWith { weeks },
            startDate = startDate,
            selectedReadingPlan = selectedReadingPlan,
        )
        val getPlansByWeek = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = database.booksRepository,
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            observeToday = { flowOf(today) },
            scoringDispatcher = testDispatcher,
        )
        useCase = MarkDueDayReadUseCase(
            observeSelectedPlan = ObserveSelectedPlanUseCase(
                planRepository = planRepository,
                getPlansByWeek = getPlansByWeek,
                resolvePlanStatus = ResolvePlanStatusUseCase(),
                getToday = { today },
            ),
            updateDayReadStatus = UpdateDayReadStatusUseCase(
                dayRepository = dayRepository,
                updatePassageReadStatus = database.updatePassageReadStatus(
                    // Its first step, so a failure here saves nothing of the day. The app tells of its marks while saving.
                    currentTimestampProvider = {
                        check(!isSaveFailing) { SAVE_ERROR }
                        ownReadingMarks.onMarkedRead()
                        0L
                    },
                    trackEvent = { _, _ -> },
                ),
                getPlansByWeekUseCase = getPlansByWeek,
                currentTimestampProvider = { 0L },
                trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                updateLock = ReadStatusUpdateLock(),
            ),
            ownReadingMarks = ownReadingMarks,
            trackEvent = { name, params ->
                trackedEvents += name to params
                savedDaysWhenTracking += savedDays()
            },
        )
    }

    private companion object {
        const val PLAN_DAYS = 3
        const val SAVE_ERROR = "The database is full"
        const val SOURCE = "home_widget"
    }
}
