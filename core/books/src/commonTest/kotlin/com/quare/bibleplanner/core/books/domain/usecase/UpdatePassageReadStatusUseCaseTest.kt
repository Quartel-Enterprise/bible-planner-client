package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.fake.FakeReadingDatabase
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class UpdatePassageReadStatusUseCaseTest {
    private lateinit var database: FakeReadingDatabase
    private lateinit var useCase: UpdatePassageReadStatusUseCase

    @BeforeTest
    fun setUp() {
        database = FakeReadingDatabase()
        database.seedBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(3, 3),
        )
        database.seedBook(
            bookId = BookId.OBA,
            versesPerChapter = listOf(2),
        )
        val timestampProvider = CurrentTimestampProvider { 0L }
        val trackEvent = TrackEvent { _, _ -> }
        val updateWholeBookReadStatusIfNeeded = UpdateWholeBookReadStatusIfNeededUseCase(
            bookDao = database.bookDao,
            chapterDao = database.chapterDao,
            trackEvent = trackEvent,
            bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
        )
        useCase = UpdatePassageReadStatusUseCase(
            updateBookReadStatus = UpdateBookReadStatusUseCase(
                bookDao = database.bookDao,
                chapterDao = database.chapterDao,
                verseDao = database.verseDao,
                currentTimestampProvider = timestampProvider,
                trackEvent = trackEvent,
                ownReadingMarks = FakeOwnReadingMarks(),
                bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
            ),
            updateWholeChapterReadStatus = UpdateWholeChapterReadStatusUseCase(
                chapterDao = database.chapterDao,
                verseDao = database.verseDao,
                updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                currentTimestampProvider = timestampProvider,
                ownReadingMarks = FakeOwnReadingMarks(),
            ),
            updateSpecificRangeChapterReadStatus = UpdateSpecificRangeChapterReadStatusUseCase(
                chapterDao = database.chapterDao,
                verseDao = database.verseDao,
                updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                currentTimestampProvider = timestampProvider,
                ownReadingMarks = FakeOwnReadingMarks(),
            ),
        )
    }

    @Test
    fun `GIVEN no passages WHEN updating THEN writes nothing`() = runTest {
        // When
        useCase(
            passages = emptyList(),
            isRead = true,
        )

        // Then
        assertTrue(database.chapterReadUpdates.isEmpty())
        assertTrue(database.verseRangeUpdates.isEmpty())
    }

    @Test
    fun `GIVEN an unread whole-book passage WHEN marking it read THEN marks the whole book read`() = runTest {
        // When
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // Then
        assertTrue(database.book(BookId.OBA).isRead)
        assertEquals(
            listOf(1, 2),
            database.readVerseNumbers(
                bookId = BookId.OBA,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN a read whole-book passage WHEN marking it unread THEN marks the whole book unread`() = runTest {
        // Given
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // When
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = false,
        )

        // Then
        assertFalse(database.book(BookId.OBA).isRead)
        assertEquals(
            emptyList(),
            database.readVerseNumbers(
                bookId = BookId.OBA,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN whole chapters WHEN marking them read THEN marks every listed chapter read`() = runTest {
        // When
        useCase(
            passage = passage(
                bookId = BookId.GEN,
                chapters = listOf(
                    chapter(number = 1),
                    chapter(number = 2),
                ),
            ),
            isRead = true,
        )

        // Then
        assertTrue(database.book(BookId.GEN).isRead)
        assertEquals(
            listOf(1, 2),
            database.chapterReadUpdates.map { it.first.toInt() },
        )
    }

    @Test
    fun `GIVEN a verse range WHEN marking it read THEN marks only that range read`() = runTest {
        // When
        useCase(
            passage = passage(
                bookId = BookId.GEN,
                chapters = listOf(
                    chapter(
                        number = 2,
                        startVerse = 1,
                        endVerse = 2,
                    ),
                ),
            ),
            isRead = true,
        )

        // Then
        assertEquals(
            listOf(1, 2),
            database.readVerseNumbers(
                bookId = BookId.GEN,
                chapterNumber = 2,
            ),
        )
        assertFalse(database.book(BookId.GEN).isRead)
    }

    @Test
    fun `GIVEN one passage already read and another unread WHEN marking both read THEN marks both read`() = runTest {
        // Given
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // When
        useCase(
            passages = listOf(
                passage(bookId = BookId.OBA),
                passage(
                    bookId = BookId.GEN,
                    chapters = listOf(chapter(number = 1)),
                ),
            ),
            isRead = true,
        )

        // Then
        assertTrue(database.book(BookId.OBA).isRead)
        assertEquals(
            listOf(1, 2, 3),
            database.readVerseNumbers(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN a read passage WHEN marking it read again THEN it stays read`() = runTest {
        // Given
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // When
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // Then
        assertTrue(database.book(BookId.OBA).isRead)
        assertEquals(
            listOf(1, 2),
            database.readVerseNumbers(
                bookId = BookId.OBA,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN an unread passage WHEN marking it unread again THEN it stays unread`() = runTest {
        // When
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = false,
        )

        // Then
        assertFalse(database.book(BookId.OBA).isRead)
        assertEquals(
            emptyList(),
            database.readVerseNumbers(
                bookId = BookId.OBA,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN one passage read and another unread WHEN marking both unread THEN neither stays read`() = runTest {
        // Given
        useCase(
            passage = passage(bookId = BookId.OBA),
            isRead = true,
        )

        // When
        useCase(
            passages = listOf(
                passage(bookId = BookId.OBA),
                passage(
                    bookId = BookId.GEN,
                    chapters = listOf(chapter(number = 1)),
                ),
            ),
            isRead = false,
        )

        // Then
        assertFalse(database.book(BookId.OBA).isRead)
        assertEquals(
            emptyList(),
            database.readVerseNumbers(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
        )
    }

    private fun passage(
        bookId: BookId,
        chapters: List<ChapterModel> = emptyList(),
    ): PassageModel = PassageModel(
        bookId = bookId,
        chapters = chapters,
        isRead = false,
        chapterRanges = null,
    )

    private fun chapter(
        number: Int,
        startVerse: Int? = null,
        endVerse: Int? = null,
    ): ChapterModel = ChapterModel(
        number = number,
        startVerse = startVerse,
        endVerse = endVerse,
        bookId = BookId.GEN,
    )
}
