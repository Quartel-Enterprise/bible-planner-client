package com.quare.bibleplanner.core.watch.presentation.glance

import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.GetTodayUseCase
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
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
import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkDueDayReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The plan has a chapter of Genesis a day, for [PLAN_WEEKS] weeks unless a test says otherwise, and starts on Monday,
 * March 2. Everything below the presenter is the real thing, over an in-memory database, so the days follow the plan's
 * own rules. It is always late in the evening in São Paulo, when the date in UTC is already the next one.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchGlanceTimelinePresenterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val timeZone = TimeZone.of("America/Sao_Paulo")
    private val eveningTime = LocalTime(
        hour = 22,
        minute = 30,
    )
    private val planStart = LocalDate.parse("2026-03-02")
    private val thirdDate = LocalDate.parse("2026-03-04")
    private val fourthDate = LocalDate.parse("2026-03-05")

    private lateinit var today: LocalDate
    private lateinit var database: InMemoryBibleDatabase
    private lateinit var planRepository: FakePlanRepository
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var userId: MutableStateFlow<String?>
    private var isSignedOut = false
    private var isSaveFailing = false
    private lateinit var changes: List<Unit>
    private lateinit var glancePresenter: WatchGlancePresenter
    private lateinit var presenter: WatchGlanceTimelinePresenter

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN an evening already on the next date in UTC WHEN loading THEN answers seven days from the local today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                datesOf(
                    "2026-03-04",
                    "2026-03-05",
                    "2026-03-06",
                    "2026-03-07",
                    "2026-03-08",
                    "2026-03-09",
                    "2026-03-10",
                ),
                days.map { day -> day.date },
            )
        }

    @Test
    fun `GIVEN the last days of a month WHEN loading THEN goes on to the next month`() = runTest(testDispatcher) {
        // Given
        prepareScenario(today = LocalDate.parse("2026-02-26"))

        // When
        val days = presenter.loadDays()

        // Then
        assertEquals(
            datesOf(
                "2026-02-26",
                "2026-02-27",
                "2026-02-28",
                "2026-03-01",
                "2026-03-02",
                "2026-03-03",
                "2026-03-04",
            ),
            days.map { day -> day.date },
        )
    }

    @Test
    fun `GIVEN the last days of a year WHEN loading THEN the dates and the states go on to the next year`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                today = LocalDate.parse("2026-12-29"),
                startDate = LocalDate.parse("2026-12-29"),
                readDays = 3,
            )

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                datesOf(
                    "2026-12-29",
                    "2026-12-30",
                    "2026-12-31",
                    "2027-01-01",
                    "2027-01-02",
                    "2027-01-03",
                    "2027-01-04",
                ).zip(
                    listOf(
                        ahead(dayIndex = 4),
                        ahead(dayIndex = 4),
                        caughtUp(dayIndex = 4),
                        dueToday(dayIndex = 4),
                        late(dayIndex = 4),
                        late(dayIndex = 4),
                        late(dayIndex = 4),
                    ),
                ),
                days.map { day -> day.date to day.uiState },
            )
        }

    @Test
    fun `GIVEN the reading of today still to do WHEN loading THEN it is late from tomorrow on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                listOf(dueToday(dayIndex = 3)) + List(6) { late(dayIndex = 3) },
                days.map { day -> day.uiState },
            )
        }

    @Test
    fun `GIVEN nothing read on the first day WHEN loading THEN the first reading is late from tomorrow on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                today = planStart,
                readDays = 0,
            )

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                listOf(firstDueToday(dayIndex = 1)) + List(6) { late(dayIndex = 1) },
                days.map { day -> day.uiState },
            )
        }

    @Test
    fun `GIVEN the reading of today done WHEN loading THEN the next one is due tomorrow and late the day after`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 3)

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                listOf(
                    caughtUp(dayIndex = 4),
                    dueToday(dayIndex = 4),
                ) + List(5) { late(dayIndex = 4) },
                days.map { day -> day.uiState },
            )
        }

    @Test
    fun `GIVEN days read ahead WHEN loading THEN stays ahead until the date of the unread day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 6)

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                listOf(
                    ahead(dayIndex = 7),
                    ahead(dayIndex = 7),
                    ahead(dayIndex = 7),
                    caughtUp(dayIndex = 7),
                    dueToday(dayIndex = 7),
                    late(dayIndex = 7),
                    late(dayIndex = 7),
                ),
                days.map { day -> day.uiState },
            )
        }

    @Test
    fun `GIVEN a reading already late WHEN loading THEN it stays the late one on every day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 1)

            // When
            val days = presenter.loadDays()

            // Then
            assertEquals(
                List(7) { late(dayIndex = 2) },
                days.map { day -> day.uiState },
            )
        }

    @Test
    fun `GIVEN a finished plan WHEN loading THEN it is done with full progress on every day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = PLAN_DAYS)

            // When
            val days = presenter.loadDays()

            // Then
            val done = WatchGlanceUiState.Connected(
                WatchTodayUiState.PlanDone(
                    totalDays = PLAN_DAYS,
                    queuedMarks = null,
                ),
            )
            assertEquals(
                List(7) { done to 1.0 },
                days.map { day -> day.uiState to day.planProgress },
            )
        }

    @Test
    fun `GIVEN a plan with no start date WHEN loading THEN every day shows the same`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            startDate = null,
            readDays = 2,
        )

        // When
        val days = presenter.loadDays()

        // Then
        assertEquals(
            List(7) { dueToday(dayIndex = 3) },
            days.map { day -> day.uiState },
        )
    }

    @Test
    fun `GIVEN an empty plan WHEN loading THEN every day has no progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            planWeeks = 0,
            readDays = 0,
        )

        // When
        val days = presenter.loadDays()

        // Then
        assertEquals(
            List(7) { 0.0 },
            days.map { day -> day.planProgress },
        )
    }

    @Test
    fun `GIVEN some days read WHEN loading THEN every day has the progress of today`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readDays = 7)

        // When
        val days = presenter.loadDays()

        // Then
        assertEquals(
            List(7) { 0.5 },
            days.map { day -> day.planProgress },
        )
    }

    // The plan ends on the third of the seven days, so this also covers the dates after its last day.
    @Test
    fun `GIVEN nothing else read WHEN each date comes THEN the glance shows what was left for it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                today = LocalDate.parse("2026-03-13"),
                readDays = PLAN_DAYS - 2,
            )
            val days = presenter.loadDays()

            // When
            val statesOnEachDate = days.map { day ->
                today = day.date
                glancePresenter.loadUiState()
            }

            // Then
            assertEquals(
                days.map { day -> day.uiState },
                statesOnEachDate,
            )
        }

    @Test
    fun `GIVEN no account WHEN loading THEN answers only today as not connected whatever plan is stored`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isSignedOut = true)
            val startDates = listOf(planStart, null)

            // When
            val answers = startDates.map { startDate ->
                planRepository.startDate.value = startDate
                presenter.loadDays()
            }

            // Then
            assertEquals(
                startDates.map { listOf(notConnectedDay()) },
                answers,
            )
        }

    @Test
    fun `GIVEN the day still to read WHEN loading after marking it THEN answers the days with it read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                today = LocalDate.parse("2026-03-08"),
                readDays = 6,
            )

            // When
            val days = presenter.loadDaysAfterMarking(location(dayIndex = 7))

            // Then
            assertEquals(
                listOf(
                    caughtUp(dayIndex = 8),
                    dueToday(dayIndex = 8),
                ) + List(5) { late(dayIndex = 8) },
                days.map { day -> day.uiState },
            )
            assertEquals(
                List(7) { 0.5 },
                days.map { day -> day.planProgress },
            )
            assertEquals(listOf(location(dayIndex = 7)), markedDays())
        }

    @Test
    fun `GIVEN a widget left yesterday for today WHEN marking its late day THEN answers from today on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)
            presenter.loadDays()
            today = fourthDate

            // When
            val days = presenter.loadDaysAfterMarking(location(dayIndex = 3))

            // Then
            assertEquals(
                WatchGlanceDay(
                    date = fourthDate,
                    uiState = dueToday(dayIndex = 4),
                    planProgress = 3.0 / PLAN_DAYS,
                ),
                days.first(),
            )
            assertEquals(listOf(location(dayIndex = 3)), markedDays())
        }

    @Test
    fun `GIVEN a day just marked WHEN marking it again THEN saves it once and answers the same days`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)
            val daysAfterFirstMark = presenter.loadDaysAfterMarking(location(dayIndex = 3))

            // When
            val days = presenter.loadDaysAfterMarking(location(dayIndex = 3))

            // Then
            assertEquals(daysAfterFirstMark, days)
            assertEquals(listOf(location(dayIndex = 3)), markedDays())
        }

    @Test
    fun `GIVEN days that are not the one to read WHEN loading after marking them THEN marks none`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)
            val daysBefore = presenter.loadDays()
            val otherDays = listOf(
                location(dayIndex = 2),
                location(dayIndex = 4),
                location(dayIndex = 3).copy(readingPlanType = ReadingPlanType.BOOKS),
            )

            // When
            val answers = otherDays.map { day -> presenter.loadDaysAfterMarking(day) }

            // Then
            assertEquals(otherDays.map { daysBefore }, answers)
            assertTrue(markedDays().isEmpty())
        }

    @Test
    fun `GIVEN no account WHEN loading after marking THEN marks nothing and answers not connected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                readDays = 2,
                isSignedOut = true,
            )

            // When
            val days = presenter.loadDaysAfterMarking(location(dayIndex = 3))

            // Then
            assertEquals(listOf(notConnectedDay()), days)
            assertTrue(markedDays().isEmpty())
            assertEquals(2, readChaptersCount())
        }

    @Test
    fun `GIVEN a save that fails WHEN loading after marking THEN answers the days with it unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)
            val daysBefore = presenter.loadDays()
            isSaveFailing = true

            // When
            val days = presenter.loadDaysAfterMarking(location(dayIndex = 3))

            // Then
            assertEquals(daysBefore, days)
            assertTrue(markedDays().isEmpty())
        }

    @Test
    fun `GIVEN days already left WHEN the day to read is read THEN tells of a change`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readDays = 2)
        runCurrent()
        val changesBefore = changes.size

        // When
        readInDatabase(dayIndexes = 3..3)
        runCurrent()

        // Then
        assertTrue(changes.size > changesBefore)
    }

    @Test
    fun `GIVEN days already left WHEN the account disconnects THEN tells of a change`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()
        val changesBefore = changes.size

        // When
        isSignedOut = true
        userId.value = null
        runCurrent()

        // Then
        assertEquals(changesBefore + 1, changes.size)
    }

    // The day to read stays the same, but the days left hold the progress of the plan, which a widget draws.
    @Test
    fun `GIVEN days already left WHEN only the progress of the plan changes THEN tells of a change`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 2)
            runCurrent()
            val changesBefore = changes.size
            val daysBefore = presenter.loadDays()

            // When
            readInDatabase(dayIndexes = 5..5)
            runCurrent()

            // Then
            assertNotEquals(daysBefore, presenter.loadDays())
            assertTrue(changes.size > changesBefore)
        }

    // Today still shows the person ahead with the same next day, but the date that day is due on moved.
    @Test
    fun `GIVEN days already left WHEN a new start date changes only the next days THEN tells of a change`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readDays = 6)
            runCurrent()
            val changesBefore = changes.size
            val daysBefore = presenter.loadDays()

            // When
            planRepository.startDate.value = LocalDate.parse("2026-03-03")
            runCurrent()

            // Then
            assertNotEquals(daysBefore, presenter.loadDays())
            assertTrue(changes.size > changesBefore)
        }

    private fun datesOf(vararg dates: String): List<LocalDate> = dates.map(LocalDate::parse)

    private fun notConnectedDay(): WatchGlanceDay = WatchGlanceDay(
        date = thirdDate,
        uiState = WatchGlanceUiState.NotConnected,
        planProgress = 0.0,
    )

    private fun reading(
        mode: PlanMode,
        dayIndex: Int,
        streakDays: Int,
    ): WatchGlanceUiState = WatchGlanceUiState.Connected(
        WatchTodayUiState.Reading(
            mode = mode,
            day = location(dayIndex),
            dayIndex = dayIndex,
            totalDays = PLAN_DAYS,
            passages = passagesOf(dayIndex),
            streakDays = streakDays,
            queuedMarks = null,
        ),
    )

    private fun firstDueToday(dayIndex: Int): WatchGlanceUiState = reading(
        mode = PlanMode.New,
        dayIndex = dayIndex,
        streakDays = 0,
    )

    // Every day before the one to read is read in these tests, so the streak is their count.
    private fun dueToday(dayIndex: Int): WatchGlanceUiState = reading(
        mode = PlanMode.OnTrack,
        dayIndex = dayIndex,
        streakDays = dayIndex - 1,
    )

    private fun late(dayIndex: Int): WatchGlanceUiState = reading(
        mode = PlanMode.Behind,
        dayIndex = dayIndex,
        streakDays = 0,
    )

    private fun caughtUp(dayIndex: Int): WatchGlanceUiState = upToDate(
        mode = PlanMode.CaughtUp,
        dayIndex = dayIndex,
    )

    private fun ahead(dayIndex: Int): WatchGlanceUiState = upToDate(
        mode = PlanMode.Ahead,
        dayIndex = dayIndex,
    )

    private fun upToDate(
        mode: PlanMode,
        dayIndex: Int,
    ): WatchGlanceUiState = WatchGlanceUiState.Connected(
        WatchTodayUiState.UpToDate(
            mode = mode,
            nextDay = location(dayIndex),
            nextDayIndex = dayIndex,
            nextPassages = passagesOf(dayIndex),
            streakDays = dayIndex - 1,
            queuedMarks = null,
        ),
    )

    private fun location(dayIndex: Int): PlanDayLocationModel = PlanDayLocationModel(
        weekNumber = (dayIndex - 1) / DAYS_PER_WEEK + 1,
        dayNumber = (dayIndex - 1) % DAYS_PER_WEEK + 1,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    private fun passagesOf(dayIndex: Int): List<PassageModel> = listOf(
        chaptersPassage(
            bookId = BookId.GEN,
            chapterNumbers = dayIndex..dayIndex,
        ),
    )

    private fun markedDays(): List<PlanDayLocationModel> = dayRepository.readStatusUpdates.map { update ->
        PlanDayLocationModel(
            weekNumber = update.weekNumber,
            dayNumber = update.dayNumber,
            readingPlanType = update.readingPlanType,
        )
    }

    private suspend fun readChaptersCount(): Int = database.booksRepository
        .getBooks()
        .sumOf { book -> book.chapters.count { chapter -> chapter.isRead } }

    private suspend fun readInDatabase(dayIndexes: IntRange) {
        database
            .updatePassageReadStatus(
                currentTimestampProvider = { 0L },
                trackEvent = { _, _ -> },
            ).invoke(
                passages = dayIndexes.flatMap(::passagesOf),
                isRead = true,
            )
    }

    private suspend fun TestScope.prepareScenario(
        today: LocalDate = thirdDate,
        startDate: LocalDate? = planStart,
        planWeeks: Int = PLAN_WEEKS,
        readDays: Int = 3,
        isSignedOut: Boolean = false,
    ) {
        this@WatchGlanceTimelinePresenterTest.today = today
        this@WatchGlanceTimelinePresenterTest.isSignedOut = isSignedOut
        userId = MutableStateFlow(USER_ID.takeUnless { isSignedOut })
        database = InMemoryBibleDatabase(testDispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = List(PLAN_DAYS) { 1 },
        )
        readInDatabase(dayIndexes = 1..readDays)
        val weeks = (1..planWeeks).map { weekNumber ->
            week(
                number = weekNumber,
                days = (1..DAYS_PER_WEEK).map { dayNumber ->
                    planDay(
                        number = dayNumber,
                        passages = passagesOf((weekNumber - 1) * DAYS_PER_WEEK + dayNumber),
                    )
                },
            )
        }
        planRepository = FakePlanRepository(
            plans = ReadingPlanType.entries.associateWith { weeks },
            startDate = startDate,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        val currentTimestampProvider = CurrentTimestampProvider {
            this@WatchGlanceTimelinePresenterTest.today.atTime(eveningTime).toTimestampIn(timeZone)
        }
        val localDateTimeProvider = LocalDateTimeProvider { timestamp ->
            Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone)
        }
        val getToday = GetTodayUseCase(
            currentTimestampProvider = currentTimestampProvider,
            localDateTimeProvider = localDateTimeProvider,
        )
        val getPlansByWeek = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = database.booksRepository,
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            observeToday = { flowOf(this@WatchGlanceTimelinePresenterTest.today) },
            scoringDispatcher = testDispatcher,
        )
        val observeSelectedPlan = ObserveSelectedPlanUseCase(
            planRepository = planRepository,
            getPlansByWeek = getPlansByWeek,
            resolvePlanStatus = ResolvePlanStatusUseCase(),
            getToday = getToday,
        )
        glancePresenter = WatchGlancePresenter(
            isSignedOut = { this@WatchGlanceTimelinePresenterTest.isSignedOut },
            observeAuthenticatedUserId = { userId },
            observeSettledUserId = { MutableSharedFlow() },
            observeSelectedPlan = observeSelectedPlan,
            markDueDayRead = MarkDueDayReadUseCase(
                observeSelectedPlan = observeSelectedPlan,
                updateDayReadStatus = UpdateDayReadStatusUseCase(
                    dayRepository = dayRepository,
                    updatePassageReadStatus = database.updatePassageReadStatus(
                        // Its first step, so a failure here saves nothing of the day.
                        currentTimestampProvider = {
                            check(!isSaveFailing) { "The database is full" }
                            currentTimestampProvider.getCurrentTimestamp()
                        },
                        trackEvent = { _, _ -> },
                    ),
                    getPlansByWeekUseCase = getPlansByWeek,
                    currentTimestampProvider = currentTimestampProvider,
                    trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                    updateLock = ReadStatusUpdateLock(),
                ),
                ownReadingMarks = FakeOwnReadingMarks(),
                trackEvent = { _, _ -> },
            ),
            scheduleWatchSync = { },
            syncStaleWatchData = { },
        )
        presenter = WatchGlanceTimelinePresenter(
            glancePresenter = glancePresenter,
            todayReadingDaysMapper = TodayReadingDaysMapper(
                resolvePlanStatus = ResolvePlanStatusUseCase(),
                getToday = getToday,
            ),
            getToday = getToday,
        )
        changes = mutableListOf<Unit>().also { collected ->
            backgroundScope.launch { presenter.observeChanges().collect(collected::add) }
        }
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
        const val PLAN_WEEKS = 2
        const val PLAN_DAYS = PLAN_WEEKS * DAYS_PER_WEEK
        const val USER_ID = "user-1"
    }
}
