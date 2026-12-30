package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.fake.ThrowingBookDao
import com.quare.bibleplanner.core.books.fake.ThrowingChapterDao
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class UpdateWholeBookReadStatusIfNeededUseCaseTest {
    private lateinit var useCase: UpdateWholeBookReadStatusIfNeededUseCase
    private lateinit var bookDao: RecordingBookDao
    private lateinit var completedBooks: List<BookId>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN an unread book WHEN its last chapter becomes read THEN fires book_completed with last_chapter source`() =
        runTest {
            // Given
            prepareScenario(
                isBookRead = false,
                chaptersRead = listOf(true, true),
            )

            // When
            useCase(BookId.GEN)

            // Then
            assertEquals(true, bookDao.lastReadStatusUpdate)
            assertEquals(
                listOf(
                    "book_completed" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "source" to "last_chapter",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an already read book WHEN all chapters remain read THEN fires nothing`() = runTest {
        // Given
        prepareScenario(
            isBookRead = true,
            chaptersRead = listOf(true, true),
        )

        // When
        useCase(BookId.GEN)

        // Then
        assertEquals(null, bookDao.lastReadStatusUpdate)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a read book WHEN a chapter becomes unread THEN unmarks the book without firing`() = runTest {
        // Given
        prepareScenario(
            isBookRead = true,
            chaptersRead = listOf(true, false),
        )

        // When
        useCase(BookId.GEN)

        // Then
        assertEquals(false, bookDao.lastReadStatusUpdate)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a book without chapters WHEN invoked THEN fires nothing`() = runTest {
        // Given
        prepareScenario(
            isBookRead = false,
            chaptersRead = emptyList(),
        )

        // When
        useCase(BookId.GEN)

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an unfinished book WHEN it is completed THEN tells the book was completed`() = runTest {
        // Given
        prepareScenario(
            isBookRead = false,
            chaptersRead = listOf(true, true),
        )

        // When
        useCase(BookId.GEN)
        runCurrent()

        // Then
        assertEquals(listOf(BookId.GEN), completedBooks)
    }

    @Test
    fun `GIVEN a finished book WHEN marking it read again THEN tells no completion`() = runTest {
        // Given
        prepareScenario(
            isBookRead = true,
            chaptersRead = listOf(true, true),
        )

        // When
        useCase(BookId.GEN)
        runCurrent()

        // Then
        assertTrue(completedBooks.isEmpty())
    }

    @Test
    fun `GIVEN no mark made in the app WHEN the book is completed THEN tells no completion but still tracks it`() =
        runTest {
            // Given
            prepareScenario(
                isBookRead = false,
                chaptersRead = listOf(true, true),
                hasJustMarked = false,
            )

            // When
            useCase(BookId.GEN)
            runCurrent()

            // Then
            assertTrue(completedBooks.isEmpty())
            assertEquals(1, trackedEvents.size)
        }

    private fun TestScope.prepareScenario(
        isBookRead: Boolean,
        chaptersRead: List<Boolean>,
        hasJustMarked: Boolean = true,
    ) {
        trackedEvents = mutableListOf()
        val bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks(hasMarked = hasJustMarked))
        completedBooks = mutableListOf<BookId>().also { collected ->
            backgroundScope.launch { bookCompletionNotifier.completedBooks.collect { collected += it } }
        }
        runCurrent()
        bookDao = RecordingBookDao(
            book = BookEntity(
                id = BookId.GEN.name,
                isRead = isBookRead,
                isFavorite = false,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
            ),
        )
        useCase = UpdateWholeBookReadStatusIfNeededUseCase(
            bookDao = bookDao,
            chapterDao = FixedChaptersDao(
                chapters = chaptersRead.mapIndexed { index, isRead ->
                    ChapterEntity(
                        id = index + 1L,
                        number = index + 1,
                        bookId = BookId.GEN.name,
                        isRead = isRead,
                        readUpdatedAt = null,
                        isReadPendingSync = false,
                    )
                },
            ),
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            bookCompletionNotifier = bookCompletionNotifier,
        )
    }
}

private class RecordingBookDao(
    private val book: BookEntity?,
) : ThrowingBookDao() {
    var lastReadStatusUpdate: Boolean? = null

    override suspend fun getBookById(bookId: String): BookEntity? = book

    override suspend fun updateBookReadStatus(
        bookId: String,
        isRead: Boolean,
    ) {
        lastReadStatusUpdate = isRead
    }
}

private class FixedChaptersDao(
    private val chapters: List<ChapterEntity>,
) : ThrowingChapterDao() {
    override suspend fun getChaptersByBookId(bookId: String): List<ChapterEntity> = chapters
}
