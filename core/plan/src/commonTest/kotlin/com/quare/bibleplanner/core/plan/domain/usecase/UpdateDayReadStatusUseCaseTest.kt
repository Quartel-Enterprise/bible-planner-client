package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateSpecificRangeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeBookReadStatusIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.fake.ThrowingBookDao
import com.quare.bibleplanner.core.plan.fake.ThrowingChapterDao
import com.quare.bibleplanner.core.plan.fake.book
import com.quare.bibleplanner.core.plan.fake.bookChapter
import com.quare.bibleplanner.core.plan.fake.day
import com.quare.bibleplanner.core.plan.fake.passage
import com.quare.bibleplanner.core.plan.fake.week
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.ReadStatusUpdate
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class UpdateDayReadStatusUseCaseTest {
    private val now = 1_700_000_000_000L

    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var useCase: UpdateDayReadStatusUseCase

    @Test
    fun `GIVEN an unread day WHEN marking it read THEN marks its passages read and stamps the day`() = runTest {
        // Given
        prepareScenario(isBookRead = false)

        // When
        useCase(
            weekNumber = 1,
            dayNumber = 1,
            isRead = true,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        )

        // Then
        assertTrue(
            booksRepository.books.value
                .single()
                .isRead,
        )
        assertEquals(
            listOf(
                ReadStatusUpdate(
                    weekNumber = 1,
                    dayNumber = 1,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                    isRead = true,
                    readTimestamp = now,
                ),
            ),
            dayRepository.readStatusUpdates,
        )
    }

    @Test
    fun `GIVEN the last unread day of the plan WHEN marking it read THEN tracks the completed week and plan`() =
        runTest {
            // Given
            prepareScenario(isBookRead = false)

            // When
            useCase(
                weekNumber = 1,
                dayNumber = 1,
                isRead = true,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            )

            // Then
            assertEquals(
                listOf(
                    "book_completed" to mapOf<String, Any>(
                        "book_id" to "oba",
                        "source" to "toggle_all",
                    ),
                    "week_completed" to mapOf<String, Any>(
                        "plan_type" to "chronological",
                        "week_number" to 1,
                    ),
                    "plan_completed" to mapOf<String, Any>("plan_type" to "chronological"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a read day WHEN marking it unread THEN clears the stamp without tracking completions`() = runTest {
        // Given
        prepareScenario(isBookRead = true)

        // When
        useCase(
            weekNumber = 1,
            dayNumber = 1,
            isRead = false,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        )

        // Then
        assertEquals(
            false,
            booksRepository.books.value
                .single()
                .isRead,
        )
        assertEquals(
            listOf(
                ReadStatusUpdate(
                    weekNumber = 1,
                    dayNumber = 1,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                    isRead = false,
                    readTimestamp = null,
                ),
            ),
            dayRepository.readStatusUpdates,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a read day WHEN marking it read again THEN keeps its passages read and its reading date`() = runTest {
        // Given
        prepareScenario(isBookRead = true)

        // When
        useCase(
            weekNumber = 1,
            dayNumber = 1,
            isRead = true,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        )

        // Then
        assertTrue(
            booksRepository.books.value
                .single()
                .isRead,
        )
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an unread day WHEN marking it unread again THEN writes nothing`() = runTest {
        // Given
        prepareScenario(isBookRead = false)

        // When
        useCase(
            weekNumber = 1,
            dayNumber = 1,
            isRead = false,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        )

        // Then
        assertEquals(
            false,
            booksRepository.books.value
                .single()
                .isRead,
        )
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an unread day WHEN marking it read twice THEN answers that only the first mark changed it`() = runTest {
        // Given
        prepareScenario(isBookRead = false)

        // When
        val answers = List(2) {
            useCase(
                weekNumber = 1,
                dayNumber = 1,
                isRead = true,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            )
        }

        // Then
        assertEquals(listOf(true, false), answers)
    }

    @Test
    fun `GIVEN an unread day WHEN a read and an unread tap overlap THEN the last one wins`() = runTest {
        // Given
        prepareScenario(isBookRead = false)

        // When
        listOf(true, false)
            .map { isRead ->
                launch {
                    useCase(
                        weekNumber = 1,
                        dayNumber = 1,
                        isRead = isRead,
                        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                    )
                }
            }.joinAll()

        // Then
        assertEquals(
            false,
            booksRepository.books.value
                .single()
                .isRead,
        )
        assertEquals(listOf(true, false), dayRepository.readStatusUpdates.map { it.isRead })
    }

    @Test
    fun `GIVEN a screen closed right after the tap WHEN marking a day THEN still saves its passages and the day`() =
        runTest {
            // Given
            prepareScenario(isBookRead = false)
            val tap = launch(start = CoroutineStart.UNDISPATCHED) {
                useCase(
                    weekNumber = 1,
                    dayNumber = 1,
                    isRead = true,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                )
            }

            // When
            tap.cancelAndJoin()

            // Then
            assertTrue(
                booksRepository.books.value
                    .single()
                    .isRead,
            )
            assertEquals(listOf(true), dayRepository.readStatusUpdates.map { it.isRead })
        }

    @Test
    fun `GIVEN a day missing from the plan WHEN updating it THEN changes nothing`() = runTest {
        // Given
        prepareScenario(isBookRead = false)

        // When
        useCase(
            weekNumber = 1,
            dayNumber = 5,
            isRead = true,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        )
        useCase(
            weekNumber = 1,
            dayNumber = 1,
            isRead = true,
            readingPlanType = ReadingPlanType.BOOKS,
        )

        // Then
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
        assertEquals(
            false,
            booksRepository.books.value
                .single()
                .isRead,
        )
    }

    private fun TestScope.prepareScenario(isBookRead: Boolean) {
        booksRepository = FakeBooksRepository(
            listOf(
                book(
                    bookId = BookId.OBA,
                    chapters = listOf(
                        bookChapter(
                            number = 1,
                            verseCount = 1,
                            isRead = isBookRead,
                        ),
                    ),
                    isRead = isBookRead,
                ),
            ),
        )
        dayRepository = FakeDayRepository(
            day = null,
            daysWithNotesCount = 0,
        )
        trackedEvents = mutableListOf()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val timestampProvider = CurrentTimestampProvider { now }
        val bookDao = BookStateBookDao(booksRepository)
        val chapterDao = BookStateChapterDao(booksRepository)
        val verseDao = BookStateVerseDao()
        val updateWholeBookReadStatusIfNeeded = UpdateWholeBookReadStatusIfNeededUseCase(
            bookDao = bookDao,
            chapterDao = chapterDao,
            trackEvent = trackEvent,
            bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
        )
        useCase = UpdateDayReadStatusUseCase(
            dayRepository = dayRepository,
            updatePassageReadStatus = UpdatePassageReadStatusUseCase(
                updateBookReadStatus = UpdateBookReadStatusUseCase(
                    bookDao = bookDao,
                    chapterDao = chapterDao,
                    verseDao = verseDao,
                    currentTimestampProvider = timestampProvider,
                    trackEvent = trackEvent,
                    ownReadingMarks = FakeOwnReadingMarks(),
                    bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
                ),
                updateWholeChapterReadStatus = UpdateWholeChapterReadStatusUseCase(
                    chapterDao = chapterDao,
                    verseDao = verseDao,
                    updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                    currentTimestampProvider = timestampProvider,
                    ownReadingMarks = FakeOwnReadingMarks(),
                ),
                updateSpecificRangeChapterReadStatus = UpdateSpecificRangeChapterReadStatusUseCase(
                    chapterDao = chapterDao,
                    verseDao = verseDao,
                    updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                    currentTimestampProvider = timestampProvider,
                    ownReadingMarks = FakeOwnReadingMarks(),
                ),
            ),
            getPlansByWeekUseCase = GetPlansByWeekUseCase(
                planRepository = FakePlanRepository(
                    plans = mapOf(
                        ReadingPlanType.CHRONOLOGICAL to listOf(
                            week(
                                number = 1,
                                days = listOf(
                                    day(
                                        number = 1,
                                        passages = listOf(passage(bookId = BookId.OBA)),
                                    ),
                                ),
                            ),
                        ),
                    ),
                    startDate = null,
                    selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                ),
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { flowOf(LocalDate.parse("2026-01-01")) },
                scoringDispatcher = StandardTestDispatcher(testScheduler),
            ),
            currentTimestampProvider = timestampProvider,
            trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase(trackEvent),
            updateLock = ReadStatusUpdateLock(),
        )
    }
}

private class BookStateBookDao(
    private val booksRepository: FakeBooksRepository,
) : ThrowingBookDao() {
    override suspend fun getBookById(bookId: String): BookEntity? = booksRepository.books.value
        .find { it.id.name == bookId }
        ?.let { book ->
            BookEntity(
                id = bookId,
                isRead = book.isRead,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
                isFavorite = false,
            )
        }

    override suspend fun updateBookReadStatus(
        bookId: String,
        isRead: Boolean,
    ) {
        booksRepository.books.value = booksRepository.books.value.map { book ->
            if (book.id.name == bookId) {
                book.copy(
                    isRead = isRead,
                    chapters = book.chapters.map { it.copy(isRead = isRead) },
                )
            } else {
                book
            }
        }
    }
}

private class BookStateChapterDao(
    private val booksRepository: FakeBooksRepository,
) : ThrowingChapterDao() {
    override suspend fun getChaptersByBookId(bookId: String): List<ChapterEntity> = booksRepository.books.value
        .filter { it.id.name == bookId }
        .flatMap { book ->
            book.chapters.map { chapter ->
                ChapterEntity(
                    id = chapter.number.toLong(),
                    number = chapter.number,
                    bookId = bookId,
                    isRead = chapter.isRead,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                )
            }
        }

    override suspend fun getChapterByBookIdAndNumber(
        bookId: String,
        chapterNumber: Int,
    ): ChapterEntity? = getChaptersByBookId(bookId).find { it.number == chapterNumber }

    override suspend fun updateChaptersReadStatusByBook(
        bookId: String,
        isRead: Boolean,
        updatedAt: Long,
    ) {}
}

private class BookStateVerseDao : ThrowingVerseDao() {
    override suspend fun getVersesByChapterId(chapterId: Long): List<VerseEntity> = emptyList()

    override suspend fun updateVersesReadStatusByBook(
        bookId: String,
        isRead: Boolean,
    ) {}
}
