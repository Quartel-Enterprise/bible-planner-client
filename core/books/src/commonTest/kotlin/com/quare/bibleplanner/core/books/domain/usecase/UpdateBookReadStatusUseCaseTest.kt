package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.fake.ThrowingBookDao
import com.quare.bibleplanner.core.books.fake.ThrowingChapterDao
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class UpdateBookReadStatusUseCaseTest {
    private lateinit var ownReadingMarks: FakeOwnReadingMarks
    private lateinit var useCase: UpdateBookReadStatusUseCase
    private lateinit var completedBooks: List<BookId>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN a book with unread chapters WHEN marking it read THEN fires book_completed with toggle_all source`() =
        runTest {
            // Given
            prepareScenario(chaptersRead = listOf(true, false))

            // When
            useCase(
                bookId = BookId.GEN,
                isRead = true,
            )

            // Then
            assertEquals(
                listOf(
                    "book_completed" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "source" to "toggle_all",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a fully read book WHEN marking it read again THEN fires nothing`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, true))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = true,
        )

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a fully read book WHEN marking it unread THEN fires nothing`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, true))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = false,
        )

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN something unread WHEN marking it read THEN tells the person just marked it`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, false))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = true,
        )

        // Then
        assertTrue(ownReadingMarks.hasMarked)
    }

    @Test
    fun `GIVEN something read WHEN unmarking it THEN does not tell a mark`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, true))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = false,
        )

        // Then
        assertFalse(ownReadingMarks.hasMarked)
    }

    @Test
    fun `GIVEN an unfinished book WHEN it is completed THEN tells the book was completed`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, false))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = true,
        )
        runCurrent()

        // Then
        assertEquals(listOf(BookId.GEN), completedBooks)
    }

    @Test
    fun `GIVEN a finished book WHEN marking it read again THEN tells no completion`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, true))

        // When
        useCase(
            bookId = BookId.GEN,
            isRead = true,
        )
        runCurrent()

        // Then
        assertTrue(completedBooks.isEmpty())
    }

    @Test
    fun `GIVEN an unfinished book WHEN a reminder button completes it THEN tells no completion`() = runTest {
        // Given
        prepareScenario(chaptersRead = listOf(true, false))

        // When
        ownReadingMarks.markOutsideApp {
            useCase(
                bookId = BookId.GEN,
                isRead = true,
            )
        }
        runCurrent()

        // Then
        assertTrue(completedBooks.isEmpty())
    }

    private fun TestScope.prepareScenario(chaptersRead: List<Boolean>) {
        trackedEvents = mutableListOf()
        ownReadingMarks = FakeOwnReadingMarks()
        val bookCompletionNotifier = BookCompletionNotifier(ownReadingMarks)
        completedBooks = mutableListOf<BookId>().also { collected ->
            backgroundScope.launch { bookCompletionNotifier.completedBooks.collect { collected += it } }
        }
        runCurrent()
        useCase = UpdateBookReadStatusUseCase(
            bookDao = SilentBookDao(),
            chapterDao = SilentChapterDao(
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
            verseDao = SilentVerseDao(),
            currentTimestampProvider = CurrentTimestampProvider { 0L },
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            ownReadingMarks = ownReadingMarks,
            bookCompletionNotifier = bookCompletionNotifier,
        )
    }
}

private class SilentBookDao : ThrowingBookDao() {
    override suspend fun updateBookReadStatus(
        bookId: String,
        isRead: Boolean,
    ) {}
}

private class SilentChapterDao(
    private val chapters: List<ChapterEntity>,
) : ThrowingChapterDao() {
    override suspend fun getChaptersByBookId(bookId: String): List<ChapterEntity> = chapters

    override suspend fun updateChaptersReadStatusByBook(
        bookId: String,
        isRead: Boolean,
        updatedAt: Long,
    ) {}
}

private class SilentVerseDao : ThrowingVerseDao() {
    override suspend fun updateVersesReadStatusByBook(
        bookId: String,
        isRead: Boolean,
    ) {}
}
