package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.TrackReadingCompletionEventsUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.plan.testing.ReadStatusUpdate
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.fake.chaptersPassage
import com.quare.bibleplanner.core.watch.fake.planDay
import com.quare.bibleplanner.core.watch.fake.planStatus
import com.quare.bibleplanner.core.watch.fake.week
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchTodayPresenterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val readTimestamp = 1_700_000_000_000L
    private val openOnPhoneEvent: Pair<String, Map<String, Any>> =
        "open_on_phone_clicked" to mapOf("destination" to "plans")

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var isSaveGateOpen: MutableStateFlow<Boolean>
    private lateinit var planFlow: MutableStateFlow<WatchPlanModel?>
    private lateinit var queuedMarks: MutableStateFlow<Int?>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var openedDestinations: MutableList<PhoneDestination>
    private var scheduledSyncs = 0
    private var isListeningActive = false
    private lateinit var presenter: WatchTodayPresenter
    private lateinit var actions: List<WatchTodayUiAction>
    private lateinit var actionsJob: Job
    private var isSaveFailing = false

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a plan that did not load yet WHEN opening the screen THEN shows it loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = null)

        // When
        runCurrent()

        // Then
        assertEquals(WatchTodayUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a next day that is the first or today or late WHEN the plan loads THEN shows it to be read`() =
        runTest(testDispatcher) {
            // Given
            val modes = listOf(PlanMode.New, PlanMode.OnTrack, PlanMode.Behind)
            prepareScenario(queuedMarks = 3)

            // When
            val states = modes.map(::stateOf)

            // Then
            assertEquals(
                modes.map { mode ->
                    WatchTodayUiState.Reading(
                        mode = mode,
                        day = location(dayNumber = 1),
                        dayIndex = 1,
                        totalDays = 2,
                        passages = passagesOf(dayNumber = 1),
                        streakDays = STREAK_DAYS,
                        queuedMarks = 3,
                    )
                },
                states,
            )
        }

    @Test
    fun `GIVEN the reading of today done or days ahead WHEN the plan loads THEN shows the next day and the streak`() =
        runTest(testDispatcher) {
            // Given
            val modes = listOf(PlanMode.CaughtUp, PlanMode.Ahead)
            prepareScenario()

            // When
            val states = modes.map(::stateOf)

            // Then
            assertEquals(
                modes.map { mode ->
                    WatchTodayUiState.UpToDate(
                        mode = mode,
                        nextDay = location(dayNumber = 1),
                        nextDayIndex = 1,
                        nextPassages = passagesOf(dayNumber = 1),
                        streakDays = STREAK_DAYS,
                        queuedMarks = null,
                    )
                },
                states,
            )
        }

    @Test
    fun `GIVEN a finished plan WHEN it loads THEN shows it done with its total of days`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = donePlan())

        // When
        runCurrent()

        // Then
        assertEquals(
            WatchTodayUiState.PlanDone(
                totalDays = 2,
                queuedMarks = null,
            ),
            presenter.uiState.value,
        )
    }

    @Test
    fun `GIVEN a plan finished offline WHEN it loads THEN shows the queued marks`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = donePlan())
        queuedMarks.value = 1

        // When
        runCurrent()

        // Then
        assertEquals(
            WatchTodayUiState.PlanDone(
                totalDays = 2,
                queuedMarks = 1,
            ),
            presenter.uiState.value,
        )
    }

    @Test
    fun `GIVEN a day to read WHEN the network drops THEN shows the queued marks`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        queuedMarks.value = 2
        runCurrent()

        // Then
        assertEquals(2, (presenter.uiState.value as WatchTodayUiState.Reading).queuedMarks)
    }

    @Test
    fun `GIVEN a day to read WHEN marking it THEN saves it and schedules a sync and shows it completed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
            assertEquals(1, scheduledSyncs)
            assertEquals(
                listOf<WatchTodayUiAction>(WatchTodayUiAction.ShowDayComplete(location(dayNumber = 1))),
                actions,
            )
        }

    @Test
    fun `GIVEN a day to read WHEN marking it THEN tracks the mark`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
    }

    @Test
    fun `GIVEN an offline watch WHEN marking the day THEN it works as it does online`() = runTest(testDispatcher) {
        // Given
        prepareScenario(queuedMarks = 0)
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
        assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
        assertEquals(1, scheduledSyncs)
        assertEquals(
            listOf<WatchTodayUiAction>(WatchTodayUiAction.ShowDayComplete(location(dayNumber = 1))),
            actions,
        )
    }

    @Test
    fun `GIVEN a slow save WHEN marking the day THEN waits for it to schedule the sync and show it completed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            isSaveGateOpen.value = false

            // When
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(0, scheduledSyncs)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a mark being saved WHEN tapping again THEN marks and tracks and shows it completed only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            isSaveGateOpen.value = false
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            isSaveGateOpen.value = true
            runCurrent()

            // Then
            assertEquals(listOf(readUpdate(dayNumber = 1)), dayRepository.readStatusUpdates)
            assertEquals(listOf(markEvent(dayNumber = 1)), trackedEvents)
            assertEquals(1, scheduledSyncs)
            assertEquals(1, actions.size)
        }

    @Test
    fun `GIVEN a save that fails WHEN marking the day THEN tracks and schedules and shows nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            isSaveFailing = true

            // When
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertTrue(trackedEvents.isEmpty())
            assertEquals(0, scheduledSyncs)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a day another device just marked WHEN marking it THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = plan(mode = PlanMode.OnTrack).copy(weeks = weeks(readDays = setOf(1))))
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertTrue(trackedEvents.isEmpty())
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a mark that ended with the page off screen WHEN it comes back THEN shows the day completed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            actionsJob.cancel()
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // When
            collectActions()
            runCurrent()

            // Then
            assertEquals(
                listOf<WatchTodayUiAction>(WatchTodayUiAction.ShowDayComplete(location(dayNumber = 1))),
                actions,
            )
        }

    @Test
    fun `GIVEN a day already marked WHEN marking the late day that follows THEN marks it too`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()
            planFlow.value = plan(
                mode = PlanMode.Behind,
                nextDayNumber = 2,
            )
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(
                listOf(readUpdate(dayNumber = 1), readUpdate(dayNumber = 2)),
                dayRepository.readStatusUpdates,
            )
            assertEquals(WatchTodayUiAction.ShowDayComplete(location(dayNumber = 2)), actions.last())
        }

    @Test
    fun `GIVEN no day to read on screen WHEN marking as read THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = null)
        val plans = listOf(null, plan(mode = PlanMode.CaughtUp), donePlan())

        // When
        plans.forEach { plan ->
            planFlow.value = plan
            runCurrent()
            presenter.onEvent(WatchTodayUiEvent.OnMarkAsReadClick)
            runCurrent()
        }

        // Then
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertTrue(trackedEvents.isEmpty())
        assertEquals(0, scheduledSyncs)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a day to read WHEN tapping it THEN opens it and tracks the tap`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnDayClick)
        runCurrent()

        // Then
        assertEquals(listOf<WatchTodayUiAction>(WatchTodayUiAction.OpenDay(location(dayNumber = 1))), actions)
        assertEquals(listOf(openEvent("day_card_clicked")), trackedEvents)
    }

    @Test
    fun `GIVEN no day to read on screen WHEN tapping the day THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = plan(mode = PlanMode.CaughtUp))
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnDayClick)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the reading of today done WHEN reading ahead THEN opens the next day and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(plan = plan(mode = PlanMode.CaughtUp))
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnReadAheadClick)
            runCurrent()

            // Then
            assertEquals(listOf<WatchTodayUiAction>(WatchTodayUiAction.OpenDay(location(dayNumber = 1))), actions)
            assertEquals(listOf(openEvent("plan_resume_reading_clicked")), trackedEvents)
        }

    @Test
    fun `GIVEN a day still to read WHEN reading ahead THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchTodayUiEvent.OnReadAheadClick)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a day to read WHEN tapping read THEN opens the reader on that day and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnReadClick)
            runCurrent()

            // Then
            assertEquals(listOf<WatchTodayUiAction>(WatchTodayUiAction.OpenReader(location(dayNumber = 1))), actions)
            assertEquals(listOf(openEvent("plan_resume_reading_clicked")), trackedEvents)
        }

    @Test
    fun `GIVEN a day to read WHEN tapping listen THEN opens the player on that day and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            isListeningActive = true
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnListenClick)
            runCurrent()

            // Then
            assertEquals(
                listOf<WatchTodayUiAction>(WatchTodayUiAction.OpenListening(location(dayNumber = 1))),
                actions,
            )
            assertEquals(
                listOf(
                    "chapter_listening_entry_clicked" to mapOf<String, Any>(
                        "source" to "watch_today",
                        "is_active" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN no day to read on screen WHEN tapping read THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(plan = null)
        val plans = listOf(null, plan(mode = PlanMode.CaughtUp), donePlan())

        // When
        plans.forEach { plan ->
            planFlow.value = plan
            runCurrent()
            presenter.onEvent(WatchTodayUiEvent.OnReadClick)
            runCurrent()
        }

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a finished plan WHEN opening the plans on the phone THEN says they opened and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(plan = donePlan())
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnOpenOnPhoneClick)
            runCurrent()

            // Then
            assertEquals(listOf(PhoneDestination.PLANS), openedDestinations)
            assertEquals(
                listOf<WatchTodayUiAction>(WatchTodayUiAction.ShowOpenOnPhoneResult(isOpened = true)),
                actions,
            )
            assertEquals(listOf(openOnPhoneEvent), trackedEvents)
        }

    @Test
    fun `GIVEN a phone out of reach WHEN opening the plans on it THEN says they did not open and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                plan = donePlan(),
                isPhoneInReach = false,
            )
            runCurrent()

            // When
            presenter.onEvent(WatchTodayUiEvent.OnOpenOnPhoneClick)
            runCurrent()

            // Then
            assertEquals(
                listOf<WatchTodayUiAction>(WatchTodayUiAction.ShowOpenOnPhoneResult(isOpened = false)),
                actions,
            )
            assertEquals(listOf(openOnPhoneEvent), trackedEvents)
        }

    private fun stateOf(mode: PlanMode): WatchTodayUiState {
        planFlow.value = plan(mode)
        testDispatcher.scheduler.runCurrent()
        return presenter.uiState.value
    }

    private fun passagesOf(dayNumber: Int): List<PassageModel> = listOf(
        chaptersPassage(
            bookId = BookId.GEN,
            chapterNumbers = dayNumber..dayNumber,
        ),
    )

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
        "source" to "watch_today",
    )

    private fun openEvent(name: String): Pair<String, Map<String, Any>> = name to mapOf(
        "week_number" to 1,
        "day_number" to 1,
        "source" to "watch_today",
    )

    private fun plan(
        mode: PlanMode,
        nextDayNumber: Int = 1,
    ): WatchPlanModel = watchPlan(
        mode = mode,
        nextDay = PlanDayRef(
            weekNumber = 1,
            dayNumber = nextDayNumber,
            globalIndex = nextDayNumber,
            passages = passagesOf(nextDayNumber),
            plannedReadDate = null,
        ),
    )

    private fun donePlan(): WatchPlanModel = watchPlan(
        mode = PlanMode.Done,
        nextDay = null,
    )

    private fun watchPlan(
        mode: PlanMode,
        nextDay: PlanDayRef?,
    ): WatchPlanModel = WatchPlanModel(
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        weeks = weeks(readDays = emptySet()),
        status = planStatus(
            mode = mode,
            nextDay = nextDay,
            totalDays = 2,
            shownStreakDays = STREAK_DAYS,
        ),
    )

    private fun weeks(readDays: Set<Int>): List<WeekPlanModel> = listOf(
        week(
            number = 1,
            days = (1..2).map { number ->
                planDay(
                    number = number,
                    passages = passagesOf(number),
                ).copy(isRead = number in readDays)
            },
        ),
    )

    private fun TestScope.collectActions() {
        actions = mutableListOf<WatchTodayUiAction>().also { collected ->
            actionsJob = backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }

    private suspend fun TestScope.prepareScenario(
        plan: WatchPlanModel? = plan(mode = PlanMode.OnTrack),
        queuedMarks: Int? = null,
        isPhoneInReach: Boolean = true,
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(2, 2),
        )
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        isSaveGateOpen = MutableStateFlow(true)
        planFlow = MutableStateFlow(plan)
        this@WatchTodayPresenterTest.queuedMarks = MutableStateFlow(queuedMarks)
        trackedEvents = mutableListOf()
        openedDestinations = mutableListOf()
        presenter = WatchTodayPresenter(
            coroutineScope = backgroundScope,
            observeWatchPlan = { planFlow.filterNotNull() },
            observeQueuedMarks = { this@WatchTodayPresenterTest.queuedMarks },
            updateDayReadStatus = UpdateDayReadStatusUseCase(
                dayRepository = GatedDayRepository(
                    dayRepository = dayRepository,
                    isGateOpen = isSaveGateOpen,
                    isFailing = { isSaveFailing },
                ),
                updatePassageReadStatus = database.updatePassageReadStatus(
                    currentTimestampProvider = { readTimestamp },
                    trackEvent = { _, _ -> },
                ),
                getPlansByWeekUseCase = GetPlansByWeekUseCase(
                    planRepository = FakePlanRepository(
                        plans = mapOf(
                            ReadingPlanType.CHRONOLOGICAL to plan(mode = PlanMode.OnTrack).weeks,
                        ),
                        startDate = null,
                        selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                    ),
                    booksRepository = database.booksRepository,
                    getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                    currentTimestampProvider = { readTimestamp },
                    localDateTimeProvider = { LocalDateTime.parse("2026-01-01T08:00") },
                    scoringDispatcher = testDispatcher,
                ),
                currentTimestampProvider = { readTimestamp },
                trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                updateLock = ReadStatusUpdateLock(),
            ),
            scheduleWatchSync = { scheduledSyncs++ },
            openOnPhone = { destination ->
                openedDestinations += destination
                isPhoneInReach
            },
            isWatchListeningActive = { _, _ -> isListeningActive },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        collectActions()
    }

    private companion object {
        const val STREAK_DAYS = 5
    }
}

// Holds the save of a day while the gate is closed, for what happens before it ends, or makes it fail.
private class GatedDayRepository(
    private val dayRepository: DayRepository,
    private val isGateOpen: MutableStateFlow<Boolean>,
    private val isFailing: () -> Boolean,
) : DayRepository by dayRepository {
    override suspend fun updateDayReadStatus(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
        isRead: Boolean,
        readTimestamp: Long?,
    ) {
        isGateOpen.first { isOpen -> isOpen }
        check(!isFailing()) { "The database is full" }
        dayRepository.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = isRead,
            readTimestamp = readTimestamp,
        )
    }
}
