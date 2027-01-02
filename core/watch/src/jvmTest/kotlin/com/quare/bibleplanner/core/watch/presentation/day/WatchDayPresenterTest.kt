package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatusUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.TrackReadingCompletionEventsUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayPassageReadStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassageUseCase
import com.quare.bibleplanner.core.watch.fake.FakeWatchSyncRepository
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The day on screen is day 2 of 3, read as Genesis 1, Genesis 2 and the whole book of Obadiah: three rows, in this
 * order. Day 1 is Exodus 1, read from the start, and day 3 is Genesis 3.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchDayPresenterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val readTimestamp = 1_700_000_000_000L
    private val exodus1 = chaptersPassage(
        bookId = BookId.EXO,
        chapterNumbers = 1..1,
    )
    private val genesis1 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..1,
    )
    private val genesis2 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 2..2,
    )
    private val genesis1To2 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..2,
    )
    private val genesis3 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 3..3,
    )
    private val obadiah = wholeBookPassage(BookId.OBA)
    private val dayPassages = listOf(genesis1To2, obadiah)

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var planRepository: FakePlanRepository
    private lateinit var watchSyncRepository: FakeWatchSyncRepository
    private lateinit var selectedVersionId: MutableStateFlow<String>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private var scheduledSyncs = 0
    private lateinit var presenter: WatchDayPresenter
    private lateinit var actions: List<WatchDayUiAction>
    private lateinit var actionsJob: Job

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a day of the plan WHEN opening it THEN shows it loading first`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = presenter.uiState.value

        // Then
        assertEquals(WatchDayUiState.Loading, state)
    }

    @Test
    fun `GIVEN chapters and a whole book WHEN the day loads THEN has a row per chapter and one for the book`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val rows = loadedState().passages

            // Then
            assertEquals(
                listOf(
                    WatchDayPassageModel(
                        passageIndex = 0,
                        chapterIndex = 0,
                        passage = genesis1.copy(chapterRanges = "1"),
                    ),
                    WatchDayPassageModel(
                        passageIndex = 0,
                        chapterIndex = 1,
                        passage = genesis2.copy(chapterRanges = "2"),
                    ),
                    WatchDayPassageModel(
                        passageIndex = 1,
                        chapterIndex = null,
                        passage = obadiah,
                    ),
                ),
                rows,
            )
        }

    @Test
    fun `GIVEN one chapter read of an unfinished passage WHEN the day loads THEN only its row is read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1))

            // When
            val state = loadedState()

            // Then
            assertEquals(listOf(true, false, false), state.readRows())
            assertEquals(1, state.readPassages)
        }

    @Test
    fun `GIVEN part of a chapter WHEN the day loads THEN its row names the verses and has their read state`() =
        runTest(testDispatcher) {
            // Given
            val firstVerses = genesisVerses(
                startVerse = 1,
                endVerse = 2,
            )
            val lastVerses = genesisVerses(
                startVerse = 3,
                endVerse = 4,
            )
            prepareScenario(
                passages = listOf(firstVerses, lastVerses),
                readPassages = listOf(firstVerses),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(listOf("1:1-2", "1:3-4"), state.passages.map { row -> row.passage.chapterRanges })
            assertEquals(listOf(true, false), state.readRows())
        }

    @Test
    fun `GIVEN one day read of three WHEN the day loads THEN shows its index and the progress of the plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = loadedState()

            // Then
            assertEquals(2, state.dayIndex)
            assertEquals(1, state.readDays)
            assertEquals(3, state.totalDays)
            assertEquals(2, state.remainingDays)
        }

    @Test
    fun `GIVEN a watch that never synced WHEN the day loads THEN shows no last sync`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = loadedState()

        // Then
        assertNull(state.lastSyncTimestamp)
    }

    @Test
    fun `GIVEN the day on screen WHEN a sync ends THEN shows its time`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        watchSyncRepository.setLastSyncTimestamp(5_000L)

        // Then
        assertEquals(5_000L, loadedState().lastSyncTimestamp)
    }

    @Test
    fun `GIVEN a day the plan does not have WHEN opening it THEN asks to close it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(dayNumber = 7)

        // When
        runCurrent()

        // Then
        assertEquals(WatchDayUiState.Loading, presenter.uiState.value)
        assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the day on screen WHEN another plan is selected THEN asks to close it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        loadedState()

        // When
        planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)
        runCurrent()

        // Then
        assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.Close), actions.distinct())
    }

    @Test
    fun `GIVEN the day covered by another screen WHEN another plan is selected THEN closes once it is back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()
            actionsJob.cancel()
            planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)
            runCurrent()

            // When
            collectActions()
            runCurrent()

            // Then
            assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.Close), actions.distinct())
        }

    @Test
    fun `GIVEN a day of a plan that is not the selected one WHEN opening it THEN never shows the other plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedPlan = ReadingPlanType.BOOKS)

            // When
            runCurrent()

            // Then
            assertEquals(WatchDayUiState.Loading, presenter.uiState.value)
        }

    @Test
    fun `GIVEN unread rows WHEN tapping one THEN marks only that one read`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val rows = loadedState().passages

        // When
        tap(rows[1])

        // Then
        assertEquals(listOf(false, true, false), loadedState().readRows())
    }

    @Test
    fun `GIVEN read rows WHEN tapping one THEN marks only that one unread`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readPassages = listOf(genesis1To2))
        val rows = loadedState().passages

        // When
        tap(rows[0])

        // Then
        assertEquals(listOf(false, true, false), loadedState().readRows())
    }

    @Test
    fun `GIVEN an unread chapter WHEN tapping it THEN tracks the chapter and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val rows = loadedState().passages

            // When
            tap(rows[1])
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    chapterEvent(
                        chapterNumber = 2,
                        isRead = true,
                    ),
                ),
                trackedEvents,
            )
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN a read chapter WHEN tapping it THEN tracks it as unread and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1))
            val rows = loadedState().passages

            // When
            tap(rows[0])
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    chapterEvent(
                        chapterNumber = 1,
                        isRead = false,
                    ),
                ),
                trackedEvents,
            )
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN an unread whole book WHEN tapping it THEN tracks the book and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val rows = loadedState().passages

            // When
            tap(rows[2])
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "book_read_toggled" to mapOf<String, Any>(
                        "book_id" to "oba",
                        "is_read" to true,
                        "source" to "watch_day",
                    ),
                ),
                trackedEvents,
            )
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN one unread row left WHEN tapping it THEN shows the day completed`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readPassages = listOf(genesis1To2))
        val rows = loadedState().passages

        // When
        tap(rows[2])
        runCurrent()

        // Then
        assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.ShowDayComplete(dayLocation(DAY_NUMBER))), actions)
        assertTrue(dayRepository.readStatusUpdates.last().isRead)
    }

    @Test
    fun `GIVEN two unread rows left WHEN tapping one THEN does not show the day completed`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readPassages = listOf(genesis1))
        val rows = loadedState().passages

        // When
        tap(rows[1])
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN one unread row left WHEN unmarking a read one THEN does not show the day completed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1To2))
            val rows = loadedState().passages

            // When
            tap(rows[0])
            runCurrent()

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN unread rows WHEN tapping two of them quickly THEN keeps both marks`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val rows = loadedState().passages

        // When
        tap(rows[0])
        tap(rows[1])

        // Then
        assertEquals(listOf(true, true, false), loadedState().readRows())
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN two unread rows left WHEN tapping both quickly THEN shows the day completed once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1))
            val rows = loadedState().passages

            // When
            tap(rows[1])
            tap(rows[2])
            runCurrent()

            // Then
            assertTrue(dayRepository.readStatusUpdates.last().isRead)
            assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.ShowDayComplete(dayLocation(DAY_NUMBER))), actions)
        }

    @Test
    fun `GIVEN one unread row left WHEN tapping it twice quickly THEN shows the day completed once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1To2))
            val rows = loadedState().passages

            // When
            tap(rows[2])
            tap(rows[2])
            runCurrent()

            // Then
            assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.ShowDayComplete(dayLocation(DAY_NUMBER))), actions)
        }

    @Test
    fun `GIVEN an unread row WHEN tapping it twice before it is drawn again THEN marks and tracks it once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val rows = loadedState().passages

            // When
            tap(rows[0])
            tap(rows[0])
            runCurrent()

            // Then
            assertEquals(listOf(true, false, false), loadedState().readRows())
            assertEquals(1, trackedEvents.size)
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN a row the plan no longer has WHEN its update fails THEN tracks and schedules nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val missingRow = loadedState().passages.first().copy(passageIndex = 9)

            // When
            tap(missingRow)
            runCurrent()

            // Then
            assertTrue(trackedEvents.isEmpty())
            assertEquals(0, scheduledSyncs)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the rows of the day WHEN tapping the label of a chapter THEN opens it and tracks the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val rows = loadedState().passages

            // When
            tapLabel(rows[1])
            runCurrent()

            // Then
            assertEquals(listOf(openReader(rowIndex = 1)), actions)
            assertEquals(listOf(openEvent(chapterNumber = 2)), trackedEvents)
        }

    @Test
    fun `GIVEN a whole book WHEN tapping its label THEN opens its row as chapter 1`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val rows = loadedState().passages

        // When
        tapLabel(rows[2])
        runCurrent()

        // Then
        assertEquals(listOf(openReader(rowIndex = 2)), actions)
        assertEquals(listOf(openEvent(chapterNumber = 1)), trackedEvents)
    }

    @Test
    fun `GIVEN an unread row WHEN tapping its label THEN does not mark it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val rows = loadedState().passages

        // When
        tapLabel(rows[0])

        // Then
        assertEquals(listOf(false, false, false), loadedState().readRows())
        assertEquals(0, scheduledSyncs)
    }

    // The screen may still hand over the row as it was drawn before the mark.
    @Test
    fun `GIVEN a row marked since it was drawn WHEN tapping its label THEN still opens its chapter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val drawnRows = loadedState().passages
            tap(drawnRows[0])
            runCurrent()

            // When
            tapLabel(drawnRows[0])
            runCurrent()

            // Then
            assertEquals(listOf(openReader(rowIndex = 0)), actions)
        }

    @Test
    fun `GIVEN the version this device reads in WHEN the day loads THEN names it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = loadedState()

        // Then
        assertEquals(VERSION_ID, state.versionId)
    }

    @Test
    fun `GIVEN the day on screen WHEN the version changes THEN names the new one`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        selectedVersionId.value = "NVI"

        // Then
        assertEquals("NVI", loadedState().versionId)
    }

    @Test
    fun `GIVEN the day on screen WHEN tapping its version THEN opens the versions and tracks the tap once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            presenter.onEvent(WatchDayUiEvent.OnVersionClick)
            runCurrent()

            // Then
            assertEquals(listOf<WatchDayUiAction>(WatchDayUiAction.OpenVersions), actions)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "bible_version_manage_clicked" to mapOf("source" to "watch_day"),
                ),
                trackedEvents,
            )
        }

    private fun TestScope.loadedState(): WatchDayUiState.Loaded {
        runCurrent()
        return assertIs<WatchDayUiState.Loaded>(presenter.uiState.value)
    }

    private fun WatchDayUiState.Loaded.readRows(): List<Boolean> = passages.map { row -> row.passage.isRead }

    private fun tap(row: WatchDayPassageModel) {
        presenter.onEvent(WatchDayUiEvent.OnPassageReadToggle(row))
    }

    private fun tapLabel(row: WatchDayPassageModel) {
        presenter.onEvent(WatchDayUiEvent.OnPassageClick(row))
    }

    private fun openReader(rowIndex: Int): WatchDayUiAction = WatchDayUiAction.OpenReader(
        day = dayLocation(DAY_NUMBER),
        rowIndex = rowIndex,
    )

    private fun openEvent(chapterNumber: Int): Pair<String, Map<String, Any>> = "chapter_clicked" to mapOf(
        "chapter_number" to chapterNumber,
        "source" to "watch_day",
    )

    private fun dayLocation(dayNumber: Int): PlanDayLocationModel = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = dayNumber,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    private fun chapterEvent(
        chapterNumber: Int,
        isRead: Boolean,
    ): Pair<String, Map<String, Any>> = "chapter_read_toggled" to mapOf(
        "plan_type" to "chronological",
        "week_number" to 1,
        "day_number" to DAY_NUMBER,
        "book_id" to "gen",
        "chapter_number" to chapterNumber,
        "is_read" to isRead,
        "source" to "watch_day",
    )

    private fun TestScope.collectActions() {
        actions = mutableListOf<WatchDayUiAction>().also { collected ->
            actionsJob = backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }

    private suspend fun TestScope.prepareScenario(
        dayNumber: Int = DAY_NUMBER,
        passages: List<PassageModel> = dayPassages,
        readPassages: List<PassageModel> = emptyList(),
        selectedPlan: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        mapOf(
            BookId.GEN to listOf(4, 2, 2),
            BookId.EXO to listOf(2, 2),
            BookId.OBA to listOf(2),
        ).forEach { (bookId, versesPerChapter) ->
            database.insertBook(
                bookId = bookId,
                versesPerChapter = versesPerChapter,
            )
        }
        val updatePassageReadStatus = database.updatePassageReadStatus(
            currentTimestampProvider = { readTimestamp },
            trackEvent = { _, _ -> },
        )
        updatePassageReadStatus(
            passages = readPassages + exodus1,
            isRead = true,
        )
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        watchSyncRepository = FakeWatchSyncRepository(lastSyncTimestamp = null)
        selectedVersionId = MutableStateFlow(VERSION_ID)
        trackedEvents = mutableListOf()
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(
                    week(
                        number = 1,
                        days = listOf(listOf(exodus1), passages, listOf(genesis3)).mapIndexed { index, dayPassages ->
                            planDay(
                                number = index + 1,
                                passages = dayPassages,
                            )
                        },
                    ),
                ),
                ReadingPlanType.BOOKS to listOf(
                    week(
                        number = 1,
                        days = listOf(genesis1, genesis2).mapIndexed { index, passage ->
                            planDay(
                                number = index + 1,
                                passages = listOf(passage),
                            )
                        },
                    ),
                ),
            ),
            startDate = null,
            selectedReadingPlan = selectedPlan,
        )
        val getPlansByWeek = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = database.booksRepository,
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            observeToday = { flowOf(LocalDate.parse("2026-01-01")) },
            scoringDispatcher = testDispatcher,
        )
        val observeSelectedPlan = ObserveSelectedPlanUseCase(
            planRepository = planRepository,
            getPlansByWeek = getPlansByWeek,
            resolvePlanStatus = ResolvePlanStatusUseCase(),
            getToday = { LocalDate.parse("2026-01-01") },
        )
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        presenter = WatchDayPresenter(
            day = dayLocation(dayNumber),
            coroutineScope = backgroundScope,
            observeSelectedPlan = observeSelectedPlan,
            booksRepository = database.booksRepository,
            watchSyncRepository = watchSyncRepository,
            watchDayPassagesMapper = WatchDayPassagesMapper(ChaptersRangeMapper()),
            markDayPassage = MarkDayPassageUseCase(
                observeSelectedPlan = observeSelectedPlan,
                booksRepository = database.booksRepository,
                watchDayPassagesMapper = WatchDayPassagesMapper(ChaptersRangeMapper()),
                updateDayPassageReadStatus = UpdateDayPassageReadStatusUseCase(
                    dayRepository = dayRepository,
                    booksRepository = database.booksRepository,
                    updatePassageReadStatus = updatePassageReadStatus,
                    getPlansByWeek = getPlansByWeek,
                    currentTimestampProvider = { readTimestamp },
                    trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                    updateLock = ReadStatusUpdateLock(),
                ),
                scheduleWatchSync = { scheduledSyncs++ },
                trackEvent = trackEvent,
            ),
            getSelectedVersionId = { selectedVersionId },
            trackEvent = trackEvent,
        )
        collectActions()
    }

    private companion object {
        const val DAY_NUMBER = 2
        const val VERSION_ID = "WEB"
    }
}
