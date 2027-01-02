package com.quare.bibleplanner.core.watch.presentation.glance

import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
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
import com.quare.bibleplanner.core.plan.testing.ReadStatusUpdate
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkDueDayReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.watch.fake.planStatus
import com.quare.bibleplanner.core.watch.presentation.GatedDayRepository
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The plan has two days: day 1 is Genesis 1 and 2 and Exodus 1, and day 2 is Genesis 3. The drawn day is day 1, and
 * nothing is read in the database, so only the presenter can stop a mark of it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchGlancePresenterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val readTimestamp = 1_700_000_000_000L

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var planFlow: MutableStateFlow<SelectedPlanModel?>
    private lateinit var userId: MutableStateFlow<String?>
    private val settledUserId = MutableSharedFlow<String?>()
    private var isSignedOut = false
    private var isSessionLoading = false
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    // Each schedule holds the marks already saved by then, which are the ones its sync can send.
    private lateinit var scheduledSyncs: MutableList<List<ReadStatusUpdate>>
    private var staleSyncRequests = 0
    private var isSaveFailing = false
    private lateinit var changes: List<Unit>
    private lateinit var presenter: WatchGlancePresenter

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN no account WHEN loading THEN shows not connected whatever plan is stored`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isSignedOut = true)
        val plans = PlanMode.entries.map(::plan) + null

        // When
        val states = plans.map { plan -> loadedStateOf(plan) }

        // Then
        assertEquals(
            plans.map { WatchGlanceUiState.NotConnected },
            states,
        )
    }

    @Test
    fun `GIVEN a next day that is the first or today or late WHEN loading THEN shows it to be read with the streak`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val modes = listOf(PlanMode.New, PlanMode.OnTrack, PlanMode.Behind)

            // When
            val states = modes.map { mode -> loadedStateOf(plan(mode)) }

            // Then
            assertEquals(
                modes.map { mode ->
                    WatchGlanceUiState.Connected(
                        WatchTodayUiState.Reading(
                            mode = mode,
                            day = location(dayNumber = 1),
                            dayIndex = 1,
                            totalDays = 2,
                            passages = passagesOf(dayNumber = 1),
                            streakDays = STREAK_DAYS,
                            queuedMarks = null,
                        ),
                    )
                },
                states,
            )
        }

    @Test
    fun `GIVEN the reading of today done or days ahead WHEN loading THEN shows up to date with the next reading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val modes = listOf(PlanMode.CaughtUp, PlanMode.Ahead)

            // When
            val states = modes.map { mode ->
                loadedStateOf(
                    plan(
                        mode = mode,
                        nextDayNumber = 2,
                    ),
                )
            }

            // Then
            assertEquals(
                modes.map { mode ->
                    WatchGlanceUiState.Connected(
                        WatchTodayUiState.UpToDate(
                            mode = mode,
                            nextDay = location(dayNumber = 2),
                            nextDayIndex = 2,
                            nextPassages = passagesOf(dayNumber = 2),
                            streakDays = STREAK_DAYS,
                            queuedMarks = null,
                        ),
                    )
                },
                states,
            )
        }

    @Test
    fun `GIVEN a finished plan WHEN loading THEN shows it done with its total of days`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = plan(mode = PlanMode.Done))

        // When
        val state = presenter.loadUiState()

        // Then
        assertEquals(
            WatchGlanceUiState.Connected(
                WatchTodayUiState.PlanDone(
                    totalDays = 2,
                    queuedMarks = null,
                ),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a connected account WHEN loading THEN asks once for a sync of stale data`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        presenter.loadUiState()

        // Then
        assertEquals(1, staleSyncRequests)
    }

    @Test
    fun `GIVEN a session that could not be refreshed offline WHEN loading THEN shows the day and asks for a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            val state = presenter.loadUiState()

            // Then
            val today = assertIs<WatchGlanceUiState.Connected>(state).today
            assertEquals(location(dayNumber = 1), assertIs<WatchTodayUiState.Reading>(today).day)
            assertEquals(1, staleSyncRequests)
        }

    @Test
    fun `GIVEN no account WHEN loading THEN asks for no sync`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isSignedOut = true)

        // When
        presenter.loadUiState()

        // Then
        assertEquals(0, staleSyncRequests)
    }

    @Test
    fun `GIVEN a connected account WHEN only observing changes THEN asks for no sync`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(1, changes.size)
        assertEquals(0, staleSyncRequests)
    }

    @Test
    fun `GIVEN the drawn day still to read WHEN marking it THEN every chapter of the day is read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
            assertEquals(
                setOf(BookId.GEN to 1, BookId.GEN to 2, BookId.EXO to 1),
                readChapters(),
            )
        }

    @Test
    fun `GIVEN the drawn day still to read WHEN marking it THEN tracks the mark of the glance`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
        }

    @Test
    fun `GIVEN the drawn day still to read WHEN marking it THEN schedules one sync once the mark is saved`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(listOf(listOf(readUpdate(dayNumber = 1))), scheduledSyncs)
        }

    @Test
    fun `GIVEN a session that could not be refreshed offline WHEN marking the day THEN it works as it does online`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
            assertEquals(listOf(listOf(readUpdate(dayNumber = 1))), scheduledSyncs)
        }

    @Test
    fun `GIVEN a session still being renewed WHEN marking the day THEN marks it without waiting for the session`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            isSessionLoading = true

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertMarkedOnce()
        }

    @Test
    fun `GIVEN the drawn day still to read WHEN marking it THEN answers what comes after it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPlanReadFromDatabase = true)

            // When
            val state = presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            val today = assertIs<WatchGlanceUiState.Connected>(state).today
            assertNotEquals(location(dayNumber = 1), (today as? WatchTodayUiState.Reading)?.day)
        }

    @Test
    fun `GIVEN a save that fails WHEN marking the day THEN still answers what to draw and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            isSaveFailing = true

            // When
            val state = presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertIs<WatchGlanceUiState.Connected>(state)
            assertTrue(trackedEvents.isEmpty())
            assertTrue(scheduledSyncs.isEmpty())
        }

    @Test
    fun `GIVEN a session still being renewed WHEN marking the day THEN waits for the session only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            isSessionLoading = true
            val start = testScheduler.currentTime

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(1.seconds.inWholeMilliseconds, testScheduler.currentTime - start)
        }

    @Test
    fun `GIVEN a session still being renewed WHEN loading THEN shows the day to read`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        isSessionLoading = true

        // When
        val state = presenter.loadUiState()

        // Then
        val today = assertIs<WatchGlanceUiState.Connected>(state).today
        assertEquals(location(dayNumber = 1), assertIs<WatchTodayUiState.Reading>(today).day)
    }

    @Test
    fun `GIVEN an overdue day WHEN marking it THEN marks it and not the one of today`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = plan(mode = PlanMode.Behind))

        // When
        presenter.loadUiStateAfterMarking(location(dayNumber = 1))

        // Then
        assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
    }

    @Test
    fun `GIVEN the drawn day read on another device WHEN marking it THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            plan = plan(
                mode = PlanMode.Behind,
                nextDayNumber = 2,
            ),
        )

        // When
        presenter.loadUiStateAfterMarking(location(dayNumber = 1))

        // Then
        assertNothingMarked()
    }

    @Test
    fun `GIVEN the same day number of another plan WHEN marking the drawn day THEN does nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                plan = plan(
                    mode = PlanMode.OnTrack,
                    readingPlanType = ReadingPlanType.BOOKS,
                ),
            )

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertNothingMarked()
        }

    @Test
    fun `GIVEN no day left to read today WHEN marking the drawn day THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val plans = listOf(PlanMode.CaughtUp, PlanMode.Ahead, PlanMode.Done).map(::plan)

        // When
        plans.forEach { plan ->
            planFlow.value = plan
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))
        }

        // Then
        assertNothingMarked()
    }

    @Test
    fun `GIVEN the account disconnected after the drawing WHEN marking the drawn day THEN does nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isSignedOut = true)

            // When
            val state = presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertEquals(WatchGlanceUiState.NotConnected, state)
            assertNothingMarked()
        }

    @Test
    fun `GIVEN a day just marked WHEN marking the same drawing again THEN marks and tracks and syncs only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPlanReadFromDatabase = true)
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // When
            presenter.loadUiStateAfterMarking(location(dayNumber = 1))

            // Then
            assertMarkedOnce()
        }

    @Test
    fun `GIVEN a day to read WHEN two taps mark it at the same time THEN marks and tracks and syncs only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPlanReadFromDatabase = true)

            // When
            List(2) {
                launch { presenter.loadUiStateAfterMarking(location(dayNumber = 1)) }
            }.joinAll()

            // Then
            assertMarkedOnce()
        }

    @Test
    fun `GIVEN a drawn glance WHEN observing starts THEN emits once`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(1, changes.size)
    }

    @Test
    fun `GIVEN a drawn glance WHEN the day to read changes THEN emits again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        planFlow.value = plan(
            mode = PlanMode.OnTrack,
            nextDayNumber = 2,
        )
        runCurrent()

        // Then
        assertEquals(2, changes.size)
    }

    @Test
    fun `GIVEN a drawn glance WHEN only the streak changes THEN emits again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        planFlow.value = plan(
            mode = PlanMode.OnTrack,
            streakDays = STREAK_DAYS + 1,
        )
        runCurrent()

        // Then
        assertEquals(2, changes.size)
    }

    @Test
    fun `GIVEN a drawn glance WHEN the account disconnects THEN emits again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        isSignedOut = true
        userId.value = null
        runCurrent()

        // Then
        assertEquals(2, changes.size)
    }

    @Test
    fun `GIVEN a glance drawn as not connected WHEN an account connects THEN emits again`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            isSignedOut = true,
            userId = null,
        )
        runCurrent()

        // When
        isSignedOut = false
        userId.value = USER_ID
        runCurrent()

        // Then
        assertEquals(2, changes.size)
    }

    @Test
    fun `GIVEN a drawn glance WHEN the plan changes in what no glance shows THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            planFlow.value = plan(mode = PlanMode.OnTrack).run {
                copy(
                    weeks = emptyList(),
                    status = status.copy(
                        readDays = status.readDays + 1,
                        streakDays = status.streakDays + 1,
                    ),
                )
            }
            runCurrent()

            // Then
            assertEquals(1, changes.size)
        }

    @Test
    fun `GIVEN a glance drawn as not connected WHEN the stored plan changes THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isSignedOut = true,
                userId = null,
            )
            runCurrent()

            // When
            planFlow.value = plan(
                mode = PlanMode.OnTrack,
                nextDayNumber = 2,
            )
            runCurrent()

            // Then
            assertEquals(1, changes.size)
        }

    // A session whose refresh failed has no authenticated user, but it isn't signed out: the glance stays as it is.
    @Test
    fun `GIVEN a session that failed to refresh WHEN the account is signed out THEN asks for a new drawing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)
            runCurrent()

            // When
            isSignedOut = true
            settledUserId.emit(null)
            runCurrent()

            // Then
            assertEquals(2, changes.size)
        }

    @Test
    fun `GIVEN a drawn glance WHEN the session fails to refresh offline THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            userId.value = null
            runCurrent()

            // Then
            assertEquals(1, changes.size)
        }

    private suspend fun loadedStateOf(plan: SelectedPlanModel?): WatchGlanceUiState {
        planFlow.value = plan
        return presenter.loadUiState()
    }

    private suspend fun readChapters(): Set<Pair<BookId, Int>> = database.booksRepository
        .getBooks()
        .flatMap { book ->
            book.chapters
                .filter { chapter -> chapter.isRead }
                .map { chapter -> book.id to chapter.number }
        }.toSet()

    private suspend fun assertNothingMarked() {
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertTrue(readChapters().isEmpty())
        assertTrue(trackedEvents.isEmpty())
        assertTrue(scheduledSyncs.isEmpty())
    }

    private fun assertMarkedOnce() {
        assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
        assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
        assertEquals(1, scheduledSyncs.size)
    }

    private fun passagesOf(dayNumber: Int): List<PassageModel> = if (dayNumber == 1) {
        listOf(
            chaptersPassage(
                bookId = BookId.GEN,
                chapterNumbers = 1..2,
            ),
            chaptersPassage(
                bookId = BookId.EXO,
                chapterNumbers = 1..1,
            ),
        )
    } else {
        listOf(
            chaptersPassage(
                bookId = BookId.GEN,
                chapterNumbers = 3..3,
            ),
        )
    }

    private fun location(dayNumber: Int): PlanDayLocationModel = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = dayNumber,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    private fun readUpdate(dayNumber: Int): ReadStatusUpdate = ReadStatusUpdate(
        weekNumber = 1,
        dayNumber = dayNumber,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        isRead = true,
        readTimestamp = readTimestamp,
    )

    private fun markEvent(dayNumber: Int): Pair<String, Map<String, Any>> = "day_read_toggled" to mapOf(
        "plan_type" to "chronological",
        "week_number" to 1,
        "day_number" to dayNumber,
        "is_read" to true,
        "source" to "watch_glance",
    )

    private fun plan(
        mode: PlanMode,
        nextDayNumber: Int = 1,
        streakDays: Int = STREAK_DAYS,
        readingPlanType: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
    ): SelectedPlanModel = SelectedPlanModel(
        readingPlanType = readingPlanType,
        weeks = listOf(
            week(
                number = 1,
                days = (1..2).map { number ->
                    planDay(
                        number = number,
                        passages = passagesOf(number),
                    )
                },
            ),
        ),
        status = planStatus(
            mode = mode,
            nextDay = PlanDayRef(
                weekNumber = 1,
                dayNumber = nextDayNumber,
                globalIndex = nextDayNumber,
                passages = passagesOf(nextDayNumber),
                plannedReadDate = null,
            ).takeIf { mode != PlanMode.Done },
            totalDays = 2,
            shownStreakDays = streakDays,
        ),
    )

    private suspend fun TestScope.prepareScenario(
        plan: SelectedPlanModel = plan(mode = PlanMode.OnTrack),
        isPlanReadFromDatabase: Boolean = false,
        isSignedOut: Boolean = false,
        userId: String? = USER_ID,
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        mapOf(
            BookId.GEN to listOf(2, 2, 2),
            BookId.EXO to listOf(2, 2),
        ).forEach { (bookId, versesPerChapter) ->
            database.insertBook(
                bookId = bookId,
                versesPerChapter = versesPerChapter,
            )
        }
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        planFlow = MutableStateFlow(plan)
        this@WatchGlancePresenterTest.userId = MutableStateFlow(userId)
        this@WatchGlancePresenterTest.isSignedOut = isSignedOut
        trackedEvents = mutableListOf()
        scheduledSyncs = mutableListOf()
        val planRepository = FakePlanRepository(
            plans = ReadingPlanType.entries.associateWith { plan(mode = PlanMode.OnTrack).weeks },
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val getPlansByWeek = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = database.booksRepository,
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            observeToday = { flowOf(LocalDate.parse("2026-01-01")) },
            scoringDispatcher = testDispatcher,
        )
        val observeSelectedPlan = if (isPlanReadFromDatabase) {
            ObserveSelectedPlanUseCase(
                planRepository = planRepository,
                getPlansByWeek = getPlansByWeek,
                resolvePlanStatus = ResolvePlanStatusUseCase(),
                getToday = { LocalDate.parse("2026-01-01") },
            )
        } else {
            ObserveSelectedPlan { planFlow.filterNotNull() }
        }
        presenter = WatchGlancePresenter(
            isSignedOut = {
                if (isSessionLoading) awaitCancellation()
                this@WatchGlancePresenterTest.isSignedOut
            },
            observeAuthenticatedUserId = { this@WatchGlancePresenterTest.userId },
            observeSettledUserId = { settledUserId },
            observeSelectedPlan = observeSelectedPlan,
            markDueDayRead = MarkDueDayReadUseCase(
                observeSelectedPlan = observeSelectedPlan,
                updateDayReadStatus = UpdateDayReadStatusUseCase(
                    dayRepository = GatedDayRepository(
                        dayRepository = dayRepository,
                        isGateOpen = MutableStateFlow(true),
                        isFailing = { isSaveFailing },
                    ),
                    updatePassageReadStatus = database.updatePassageReadStatus(
                        currentTimestampProvider = { readTimestamp },
                        trackEvent = { _, _ -> },
                    ),
                    getPlansByWeekUseCase = getPlansByWeek,
                    currentTimestampProvider = { readTimestamp },
                    trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                    updateLock = ReadStatusUpdateLock(),
                ),
                ownReadingMarks = FakeOwnReadingMarks(),
                trackEvent = { name, params -> trackedEvents += name to params },
            ),
            scheduleWatchSync = { scheduledSyncs += dayRepository.readStatusUpdates.toList() },
            syncStaleWatchData = { staleSyncRequests++ },
        )
        changes = mutableListOf<Unit>().also { collected ->
            backgroundScope.launch { presenter.observeChanges().collect(collected::add) }
        }
    }

    private companion object {
        const val STREAK_DAYS = 5
        const val USER_ID = "user-1"
    }
}
