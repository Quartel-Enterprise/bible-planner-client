package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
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
import com.quare.bibleplanner.core.watch.fake.chaptersPassage
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.planDay
import com.quare.bibleplanner.core.watch.fake.week
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The day is read as Genesis 1, Genesis 2 and the whole book of Obadiah: three rows, in this order. */
internal class MarkDayPassageUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val readTimestamp = 1_700_000_000_000L
    private val day = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val genesis1 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..1,
    )
    private val genesis1To2 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..2,
    )
    private val obadiah = wholeBookPassage(BookId.OBA)

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var observeWatchPlan: ObserveWatchPlan
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private var scheduledSyncs = 0
    private lateinit var markDayPassage: MarkDayPassageUseCase

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN one unread row left WHEN marking it THEN completes the day`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readPassages = listOf(genesis1To2))

        // When
        val isDayCompleted = mark(
            row = rows()[2],
            isRead = true,
        )

        // Then
        assertTrue(isDayCompleted)
        assertEquals(listOf(true, true, true), readRows())
    }

    @Test
    fun `GIVEN more unread rows WHEN marking one THEN marks only it and does not complete the day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isDayCompleted = mark(
                row = rows()[1],
                isRead = true,
            )

            // Then
            assertFalse(isDayCompleted)
            assertEquals(listOf(false, true, false), readRows())
        }

    @Test
    fun `GIVEN a completed day WHEN unmarking a row THEN unmarks only it and does not complete the day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1To2, obadiah))

            // When
            val isDayCompleted = mark(
                row = rows()[0],
                isRead = false,
            )

            // Then
            assertFalse(isDayCompleted)
            assertEquals(listOf(false, true, true), readRows())
        }

    @Test
    fun `GIVEN a completed day WHEN marking a read row again THEN does not complete it again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1To2, obadiah))

            // When
            val isDayCompleted = mark(
                row = rows()[2],
                isRead = true,
            )

            // Then
            assertFalse(isDayCompleted)
        }

    @Test
    fun `GIVEN two unread rows left WHEN marking both at once THEN only the last mark completes the day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(genesis1))
            val unreadRows = rows().drop(1)

            // When
            val results = unreadRows
                .map { row ->
                    async {
                        mark(
                            row = row,
                            isRead = true,
                        )
                    }
                }.awaitAll()

            // Then
            assertEquals(listOf(false, true), results)
            assertEquals(listOf(true, true, true), readRows())
        }

    @Test
    fun `GIVEN a chapter split in two rows WHEN marking the first THEN the other verses stay unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                passages = listOf(
                    genesisVerses(
                        startVerse = 1,
                        endVerse = 2,
                    ),
                    genesisVerses(
                        startVerse = 3,
                        endVerse = 4,
                    ),
                ),
            )

            // When
            val isDayCompleted = mark(
                row = rows()[0],
                isRead = true,
            )

            // Then
            assertFalse(isDayCompleted)
            assertEquals(listOf(true, false), readRows())
        }

    @Test
    fun `GIVEN a chapter WHEN marking it THEN tracks it with the source and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            mark(
                row = rows()[1],
                isRead = true,
            )

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_read_toggled" to mapOf(
                        "plan_type" to "chronological",
                        "week_number" to 1,
                        "day_number" to 1,
                        "book_id" to "gen",
                        "chapter_number" to 2,
                        "is_read" to true,
                        "source" to SOURCE,
                    ),
                ),
                trackedEvents,
            )
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN a read whole book WHEN unmarking it THEN tracks the book and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readPassages = listOf(obadiah))

            // When
            mark(
                row = rows()[2],
                isRead = false,
            )

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "book_read_toggled" to mapOf(
                        "book_id" to "oba",
                        "is_read" to false,
                        "source" to SOURCE,
                    ),
                ),
                trackedEvents,
            )
            assertEquals(1, scheduledSyncs)
        }

    @Test
    fun `GIVEN a row the plan no longer has WHEN marking it THEN completes and tracks and schedules nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val missingRow = rows().first().copy(passageIndex = 9)

            // When
            val isDayCompleted = mark(
                row = missingRow,
                isRead = true,
            )

            // Then
            assertFalse(isDayCompleted)
            assertTrue(trackedEvents.isEmpty())
            assertEquals(0, scheduledSyncs)
        }

    @Test
    fun `GIVEN a screen that closes right after the tap WHEN marking THEN still marks and schedules a sync`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val row = rows()[1]

            // When
            val screen = launch(start = CoroutineStart.UNDISPATCHED) {
                mark(
                    row = row,
                    isRead = true,
                )
            }
            screen.cancelAndJoin()

            // Then
            assertEquals(listOf(false, true, false), readRows())
            assertEquals(1, scheduledSyncs)
        }

    private suspend fun mark(
        row: WatchDayPassageModel,
        isRead: Boolean,
    ): Boolean = markDayPassage(
        day = day,
        row = row,
        isRead = isRead,
        source = SOURCE,
    )

    private suspend fun rows(): List<WatchDayPassageModel> = WatchDayPassagesMapper(ChaptersRangeMapper()).map(
        planDay = checkNotNull(observeWatchPlan().first().findDay(day)),
        books = database.booksRepository.getBooks(),
    )

    private suspend fun readRows(): List<Boolean> = rows().map { row -> row.passage.isRead }

    private suspend fun prepareScenario(
        passages: List<PassageModel> = listOf(genesis1To2, obadiah),
        readPassages: List<PassageModel> = emptyList(),
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        mapOf(
            BookId.GEN to listOf(4, 2),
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
            passages = readPassages,
            isRead = true,
        )
        val planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = passages,
                            ),
                        ),
                    ),
                ),
            ),
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val getPlansByWeek = GetPlansByWeekUseCase(
            planRepository = planRepository,
            booksRepository = database.booksRepository,
            getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
            currentTimestampProvider = { readTimestamp },
            localDateTimeProvider = { LocalDateTime.parse("2026-01-01T08:00") },
            scoringDispatcher = testDispatcher,
        )
        observeWatchPlan = ObserveWatchPlanUseCase(
            planRepository = planRepository,
            getPlansByWeek = getPlansByWeek,
            resolvePlanStatus = ResolvePlanStatusUseCase(),
            currentTimestampProvider = { readTimestamp },
            localDateTimeProvider = { LocalDateTime.parse("2026-01-01T08:00") },
            appForegroundStateHolder = AppForegroundStateHolder(),
        )
        trackedEvents = mutableListOf()
        markDayPassage = MarkDayPassageUseCase(
            observeWatchPlan = observeWatchPlan,
            booksRepository = database.booksRepository,
            watchDayPassagesMapper = WatchDayPassagesMapper(ChaptersRangeMapper()),
            updateDayPassageReadStatus = UpdateDayPassageReadStatusUseCase(
                dayRepository = FakeDayRepository(
                    daysWithNotesCount = 0,
                    day = null,
                ),
                booksRepository = database.booksRepository,
                updatePassageReadStatus = updatePassageReadStatus,
                getPlansByWeek = getPlansByWeek,
                currentTimestampProvider = { readTimestamp },
                trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { _, _ -> },
                updateLock = ReadStatusUpdateLock(),
            ),
            scheduleWatchSync = { scheduledSyncs++ },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val SOURCE = "watch_reader"
    }
}
