package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.plan.testing.ReadStatusUpdate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class UpdateDayPassageReadStatusUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val readTimestamp = 1_700_000_000_000L
    private val planDay = DayModel(
        number = 1,
        passages = listOf(
            PassageModel(
                bookId = BookId.GEN,
                chapters = listOf(chapter(number = 1), chapter(number = 2)),
                isRead = false,
                chapterRanges = "1-2",
            ),
            PassageModel(
                bookId = BookId.OBA,
                chapters = emptyList(),
                isRead = false,
                chapterRanges = null,
            ),
        ),
        isRead = false,
        totalVerses = 0,
        readVerses = 0,
        readTimestamp = null,
        plannedReadDate = null,
        notes = null,
        isToday = false,
    )
    private lateinit var useCase: UpdateDayPassageReadStatusUseCase
    private lateinit var database: InMemoryBibleDatabase
    private lateinit var dayRepository: FakeDayRepository
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN an unread chapter WHEN marking it THEN reads it and keeps the unfinished day unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val result = useCase(
                weekNumber = 1,
                dayNumber = 1,
                passageIndex = 0,
                chapterIndex = 0,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )

            // Then
            assertTrue(result.isSuccess)
            assertEquals(listOf(true, false), book(BookId.GEN).chapters.map { it.isRead })
            assertEquals(
                listOf(
                    dayUpdate(
                        isRead = false,
                        readTimestamp = null,
                    ),
                ),
                dayRepository.readStatusUpdates,
            )
        }

    @Test
    fun `GIVEN a screen closed right after the tap WHEN marking a passage THEN still saves it and the day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val tap = launch(start = CoroutineStart.UNDISPATCHED) {
                markPassage(
                    passageIndex = 0,
                    chapterIndex = 0,
                    isRead = true,
                )
            }

            // When
            tap.cancelAndJoin()

            // Then
            assertEquals(listOf(true, false), book(BookId.GEN).chapters.map { it.isRead })
            assertEquals(1, dayRepository.readStatusUpdates.size)
        }

    @Test
    fun `GIVEN an unread whole book passage WHEN marking the entire book THEN reads every chapter of it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val result = useCase(
                weekNumber = 1,
                dayNumber = 1,
                passageIndex = 1,
                chapterIndex = null,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )

            // Then
            assertTrue(result.isSuccess)
            assertTrue(book(BookId.OBA).isRead)
            assertEquals(listOf(false, false), book(BookId.GEN).chapters.map { it.isRead })
        }

    @Test
    fun `GIVEN only one unread chapter left WHEN marking it THEN marks the whole day read now`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            listOf(
                0 to 0,
                1 to null,
            ).forEach { (passageIndex, chapterIndex) ->
                useCase(
                    weekNumber = 1,
                    dayNumber = 1,
                    passageIndex = passageIndex,
                    chapterIndex = chapterIndex,
                    isRead = true,
                    readingPlanType = ReadingPlanType.BOOKS,
                )
            }

            // When
            useCase(
                weekNumber = 1,
                dayNumber = 1,
                passageIndex = 0,
                chapterIndex = 1,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )

            // Then
            assertEquals(
                dayUpdate(
                    isRead = true,
                    readTimestamp = readTimestamp,
                ),
                dayRepository.readStatusUpdates.last(),
            )
        }

    @Test
    fun `GIVEN a read chapter WHEN marking it read again THEN it stays read`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        repeat(2) {
            useCase(
                weekNumber = 1,
                dayNumber = 1,
                passageIndex = 0,
                chapterIndex = 0,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )
        }

        // Then
        assertEquals(listOf(true, false), book(BookId.GEN).chapters.map { it.isRead })
    }

    @Test
    fun `GIVEN an unread chapter WHEN marking it unread again THEN it stays unread`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val result = markPassage(
            passageIndex = 0,
            chapterIndex = 0,
            isRead = false,
        )

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(false, false), book(BookId.GEN).chapters.map { it.isRead })
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
    }

    @Test
    fun `GIVEN a chapter with some verses read WHEN marking it unread THEN keeps the verses read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            readFirstVersesOfGenesis(endVerse = 2)

            // When
            val results = listOf(0, null).map { chapterIndex ->
                markPassage(
                    passageIndex = 0,
                    chapterIndex = chapterIndex,
                    isRead = false,
                )
            }

            // Then
            assertTrue(results.all(Result<Unit>::isSuccess))
            assertEquals(
                listOf(true, true, false),
                book(BookId.GEN)
                    .chapters
                    .first()
                    .verses
                    .map { it.isRead },
            )
            assertTrue(dayRepository.readStatusUpdates.isEmpty())
        }

    @Test
    fun `GIVEN the last unread passage of the plan WHEN marking it read THEN tracks the completed week and plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            markPassage(
                passageIndex = 0,
                chapterIndex = null,
                isRead = true,
            )
            val eventsBefore = trackedEvents.toList()

            // When
            markPassage(
                passageIndex = 1,
                chapterIndex = null,
                isRead = true,
            )

            // Then
            assertTrue(eventsBefore.isEmpty())
            assertEquals(
                listOf(
                    "week_completed" to mapOf<String, Any>(
                        "plan_type" to "books",
                        "week_number" to 1,
                    ),
                    "plan_completed" to mapOf<String, Any>("plan_type" to "books"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a read day WHEN marking one of its passages read again THEN keeps the date it was read on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            markWholeDayRead()
            dayRepository.readStatusUpdates.clear()

            // When
            val result = markPassage(
                passageIndex = 1,
                chapterIndex = null,
                isRead = true,
            )

            // Then
            assertTrue(result.isSuccess)
            assertTrue(dayRepository.readStatusUpdates.isEmpty())
            assertTrue(book(BookId.OBA).isRead)
        }

    @Test
    fun `GIVEN a read day WHEN marking one of its passages unread THEN only that passage and the day are unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            markWholeDayRead()

            // When
            markPassage(
                passageIndex = 1,
                chapterIndex = null,
                isRead = false,
            )

            // Then
            assertFalse(book(BookId.OBA).isRead)
            assertEquals(listOf(true, true), book(BookId.GEN).chapters.map { it.isRead })
            assertEquals(
                dayUpdate(
                    isRead = false,
                    readTimestamp = null,
                ),
                dayRepository.readStatusUpdates.last(),
            )
        }

    @Test
    fun `GIVEN the chronological plan WHEN marking a chapter THEN reads the day from that plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(planType = ReadingPlanType.CHRONOLOGICAL)

            // When
            val result = useCase(
                weekNumber = 1,
                dayNumber = 1,
                passageIndex = 0,
                chapterIndex = 1,
                isRead = true,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            )

            // Then
            assertTrue(result.isSuccess)
            assertEquals(listOf(false, true), book(BookId.GEN).chapters.map { it.isRead })
            assertEquals(ReadingPlanType.CHRONOLOGICAL, dayRepository.readStatusUpdates.single().readingPlanType)
        }

    @Test
    fun `GIVEN a location outside the plan WHEN marking THEN fails without touching anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val invalidRequests = listOf(
                Triple(
                    first = 9,
                    second = 1,
                    third = 0 to null,
                ),
                Triple(
                    first = 1,
                    second = 9,
                    third = 0 to null,
                ),
                Triple(
                    first = 1,
                    second = 1,
                    third = 5 to null,
                ),
                Triple(
                    first = 1,
                    second = 1,
                    third = -1 to null,
                ),
                Triple(
                    first = 1,
                    second = 1,
                    third = 0 to 2,
                ),
                Triple(
                    first = 1,
                    second = 1,
                    third = 0 to -1,
                ),
            )

            // When
            val results = invalidRequests.map { (weekNumber, dayNumber, passage) ->
                useCase(
                    weekNumber = weekNumber,
                    dayNumber = dayNumber,
                    passageIndex = passage.first,
                    chapterIndex = passage.second,
                    isRead = true,
                    readingPlanType = ReadingPlanType.BOOKS,
                )
            }

            // Then
            assertTrue(results.all(Result<Unit>::isFailure))
            assertTrue(dayRepository.readStatusUpdates.isEmpty())
            assertEquals(listOf(false, false), book(BookId.GEN).chapters.map { it.isRead })
        }

    private suspend fun markWholeDayRead() {
        planDay.passages.indices.forEach { passageIndex ->
            markPassage(
                passageIndex = passageIndex,
                chapterIndex = null,
                isRead = true,
            )
        }
    }

    private suspend fun readFirstVersesOfGenesis(endVerse: Int) {
        val updatePassageReadStatus = database.updatePassageReadStatus(
            currentTimestampProvider = { readTimestamp },
            trackEvent = { _, _ -> },
        )
        updatePassageReadStatus(
            passage = planDay.passages.first().copy(
                chapters = listOf(
                    ChapterModel(
                        number = 1,
                        startVerse = 1,
                        endVerse = endVerse,
                        bookId = BookId.GEN,
                    ),
                ),
            ),
            isRead = true,
        )
    }

    private suspend fun markPassage(
        passageIndex: Int,
        chapterIndex: Int?,
        isRead: Boolean,
    ): Result<Unit> = useCase(
        weekNumber = 1,
        dayNumber = 1,
        passageIndex = passageIndex,
        chapterIndex = chapterIndex,
        isRead = isRead,
        readingPlanType = ReadingPlanType.BOOKS,
    )

    private suspend fun book(bookId: BookId): BookDataModel = database.booksRepository
        .getBooksFlow()
        .first()
        .single { it.id == bookId }

    private fun chapter(number: Int): ChapterModel = ChapterModel(
        number = number,
        startVerse = null,
        endVerse = null,
        bookId = BookId.GEN,
    )

    private fun dayUpdate(
        isRead: Boolean,
        readTimestamp: Long?,
    ): ReadStatusUpdate = ReadStatusUpdate(
        weekNumber = 1,
        dayNumber = 1,
        readingPlanType = ReadingPlanType.BOOKS,
        isRead = isRead,
        readTimestamp = readTimestamp,
    )

    private suspend fun TestScope.prepareScenario(planType: ReadingPlanType = ReadingPlanType.BOOKS) {
        database = InMemoryBibleDatabase(testDispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(3, 2),
        )
        database.insertBook(
            bookId = BookId.OBA,
            versesPerChapter = listOf(2),
        )
        dayRepository = FakeDayRepository(
            day = null,
            daysWithNotesCount = 0,
        )
        useCase = UpdateDayPassageReadStatusUseCase(
            dayRepository = dayRepository,
            booksRepository = database.booksRepository,
            updatePassageReadStatus = database.updatePassageReadStatus(
                currentTimestampProvider = { readTimestamp },
                trackEvent = { _, _ -> },
            ),
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = FakePlanRepository(
                    plans = mapOf(
                        planType to listOf(
                            WeekPlanModel(
                                number = 1,
                                days = listOf(planDay),
                            ),
                        ),
                    ),
                    startDate = null,
                    selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                ),
                booksRepository = database.booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                currentTimestampProvider = { readTimestamp },
                localDateTimeProvider = {
                    LocalDateTime(
                        LocalDate(
                            year = 2026,
                            month = 1,
                            day = 1,
                        ),
                        LocalTime(8, 0),
                    )
                },
            ),
            currentTimestampProvider = { readTimestamp },
            trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase { name, params ->
                trackedEvents += name to params
            },
            updateLock = ReadStatusUpdateLock(),
        )
    }
}
