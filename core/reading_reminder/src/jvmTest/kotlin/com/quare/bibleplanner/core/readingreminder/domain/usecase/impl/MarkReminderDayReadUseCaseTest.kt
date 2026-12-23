package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.AreAllPassagesReadUseCase
import com.quare.bibleplanner.core.books.domain.usecase.IsChapterReadUseCase
import com.quare.bibleplanner.core.books.domain.usecase.IsPassageReadUseCase
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterReadUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateSpecificRangeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeBookReadStatusIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.TrackReadingCompletionEventsUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.dao.BookDao
import com.quare.bibleplanner.core.provider.room.dao.ChapterDao
import com.quare.bibleplanner.core.provider.room.dao.VerseDao
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.readingreminder.fake.book
import com.quare.bibleplanner.core.readingreminder.fake.day
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import java.lang.reflect.Proxy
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
    private val readChapters: Set<Int>
        get() = booksRepository.books.value
            .single()
            .chapters
            .filter { chapter -> chapter.isRead }
            .map { chapter -> chapter.number }
            .toSet()
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var dayRepository: FakeDayRepository
    private lateinit var useCase: MarkReminderDayReadUseCase

    @Test
    fun `GIVEN the notification of yesterday WHEN marking it as read THEN reads that day and not today`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptySet())

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), readChapters)
        assertEquals(setOf(yesterdayLocation), dayRepository.readTimestamps.value.keys)
    }

    @Test
    fun `GIVEN a partly read day WHEN marking it as read THEN reads the rest of it`() = runTest {
        // Given
        prepareScenario(initialReadChapters = setOf(1))

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), readChapters)
    }

    @Test
    fun `GIVEN a day already read in the app WHEN marking it as read THEN it stays read`() = runTest {
        // Given
        prepareScenario(initialReadChapters = setOf(1, 2))

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), readChapters)
    }

    @Test
    fun `GIVEN the button pressed once WHEN pressing it again THEN the day stays read`() = runTest {
        // Given
        prepareScenario(initialReadChapters = emptySet())
        useCase(yesterdayLocation)

        // When
        useCase(yesterdayLocation)

        // Then
        assertEquals(setOf(1, 2), readChapters)
    }

    @Test
    fun `GIVEN an unread day WHEN marking it as read THEN tracks the toggle with the reminder as its source`() =
        runTest {
            // Given
            prepareScenario(initialReadChapters = emptySet())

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
        prepareScenario(initialReadChapters = emptySet())

        // When
        useCase(missingLocation)

        // Then
        assertTrue(readChapters.isEmpty())
        assertTrue(dayRepository.readStatusUpdates.isEmpty())
    }

    private fun TestScope.prepareScenario(initialReadChapters: Set<Int>) {
        booksRepository = FakeBooksRepository(
            listOf(
                book(
                    bookId = BookId.GEN,
                    chapterCount = 5,
                    readChapters = initialReadChapters,
                ),
            ),
        )
        dayRepository = FakeDayRepository(
            daysWithNotesCount = 0,
            day = null,
        )
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val timestampProvider = CurrentTimestampProvider { NOW }
        val bookDao = BookStateBookDao(booksRepository)
        val chapterDao = BookStateChapterDao(booksRepository)
        val verseDao = NoVersesDao()
        val updateWholeBookReadStatusIfNeeded = UpdateWholeBookReadStatusIfNeededUseCase(
            bookDao = bookDao,
            chapterDao = chapterDao,
            trackEvent = trackEvent,
        )
        useCase = MarkReminderDayReadUseCase(
            updateDayReadStatus = UpdateDayReadStatusUseCase(
                dayRepository = dayRepository,
                updatePassageReadStatus = UpdatePassageReadStatusUseCase(
                    updateBookReadStatus = UpdateBookReadStatusUseCase(
                        bookDao = bookDao,
                        chapterDao = chapterDao,
                        verseDao = verseDao,
                        currentTimestampProvider = timestampProvider,
                        trackEvent = trackEvent,
                    ),
                    areAllPassagesRead = AreAllPassagesReadUseCase(
                        IsPassageReadUseCase(
                            bookDao = bookDao,
                            chapterDao = chapterDao,
                            isChapterRead = IsChapterReadUseCase(
                                chapterDao = chapterDao,
                                verseDao = verseDao,
                                isWholeChapterRead = IsWholeChapterReadUseCase(
                                    chapterDao = chapterDao,
                                    verseDao = verseDao,
                                ),
                            ),
                        ),
                    ),
                    updateWholeChapterReadStatus = UpdateWholeChapterReadStatusUseCase(
                        chapterDao = chapterDao,
                        verseDao = verseDao,
                        updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                        currentTimestampProvider = timestampProvider,
                    ),
                    updateSpecificRangeChapterReadStatus = UpdateSpecificRangeChapterReadStatusUseCase(
                        chapterDao = chapterDao,
                        verseDao = verseDao,
                        updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                        currentTimestampProvider = timestampProvider,
                    ),
                ),
                getPlansByWeekUseCase = GetPlansByWeekUseCase(
                    planRepository = FakePlanRepository(
                        plans = mapOf(ReadingPlanType.CHRONOLOGICAL to listOf(planWeek)),
                        startDate = startDate,
                        selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
                    ),
                    booksRepository = booksRepository,
                    getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                    currentTimestampProvider = timestampProvider,
                    localDateTimeProvider = {
                        today.atTime(
                            LocalTime(
                                hour = 0,
                                minute = 5,
                            ),
                        )
                    },
                    scoringDispatcher = StandardTestDispatcher(testScheduler),
                ),
                currentTimestampProvider = timestampProvider,
                trackReadingCompletionEvents = TrackReadingCompletionEventsUseCase(trackEvent),
            ),
            trackEvent = trackEvent,
        )
    }

    private companion object {
        const val NOW = 1_765_339_200_000L
    }
}

// The DAOs have dozens of methods and marking a day uses a few: the rest fail when called.
private inline fun <reified T : Any> unexpectedCalls(): T = Proxy.newProxyInstance(
    T::class.java.classLoader,
    arrayOf(T::class.java),
) { _, method, _ -> error("Unexpected call to ${method.name}") } as T

private class BookStateBookDao(
    private val booksRepository: FakeBooksRepository,
) : BookDao by unexpectedCalls() {
    override suspend fun getBookById(bookId: String): BookEntity? = booksRepository.books.value
        .find { book -> book.id.name == bookId }
        ?.let { book ->
            BookEntity(
                id = bookId,
                isRead = book.isRead,
                isFavorite = false,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
            )
        }

    override suspend fun updateBookReadStatus(
        bookId: String,
        isRead: Boolean,
    ) {
        booksRepository.books.value = booksRepository.books.value.map { book ->
            if (book.id.name == bookId) book.copy(isRead = isRead) else book
        }
    }
}

// The books of a scenario are a single one, so the number of a chapter is also its id.
private class BookStateChapterDao(
    private val booksRepository: FakeBooksRepository,
) : ChapterDao by unexpectedCalls() {
    override suspend fun getChaptersByBookId(bookId: String): List<ChapterEntity> = booksRepository.books.value
        .filter { book -> book.id.name == bookId }
        .flatMap { book -> book.chapters }
        .map { chapter ->
            ChapterEntity(
                id = chapter.number.toLong(),
                number = chapter.number,
                bookId = bookId,
                isRead = chapter.isRead,
                readUpdatedAt = null,
                isReadPendingSync = false,
            )
        }

    override suspend fun getChapterByBookIdAndNumber(
        bookId: String,
        chapterNumber: Int,
    ): ChapterEntity? = getChaptersByBookId(bookId).find { chapter -> chapter.number == chapterNumber }

    override suspend fun updateChapterReadStatus(
        chapterId: Long,
        isRead: Boolean,
        updatedAt: Long,
    ) {
        booksRepository.books.value = booksRepository.books.value.map { book ->
            book.copy(
                chapters = book.chapters.map { chapter ->
                    if (chapter.number.toLong() == chapterId) chapter.copy(isRead = isRead) else chapter
                },
            )
        }
    }
}

private class NoVersesDao : VerseDao by unexpectedCalls() {
    override suspend fun getVersesByChapterId(chapterId: Long): List<VerseEntity> = emptyList()

    override suspend fun updateVersesReadStatusByChapter(
        chapterId: Long,
        isRead: Boolean,
    ) {}
}
