package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.covers.data.repository.BookFinaleRepositoryImpl
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.fixture.bookModel
import com.quare.bibleplanner.core.covers.fixture.bookSlugs
import com.quare.bibleplanner.core.covers.fixture.findTestBookId
import com.quare.bibleplanner.core.covers.fixture.readChapter
import com.quare.bibleplanner.core.covers.fixture.unreadChapter
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.testing.FakeSyncedPreferenceDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BookFinaleUseCasesTest {
    private lateinit var books: FakeBooksRepository
    private lateinit var dao: FakeSyncedPreferenceDao
    private lateinit var markSeen: MarkBookFinaleSeenUseCase
    private lateinit var observeState: ObserveBookCoverStateUseCase
    private lateinit var observeStates: ObserveBookCoverStatesUseCase

    @Test
    fun `GIVEN a finished book WHEN marking its finale as seen THEN keeps when its last chapter was read`() = runTest {
        // Given
        prepareScenario(books = listOf(ruth(readChapter(1, 40L), readChapter(2, 20L), readChapter(3, null))))

        // When
        markSeen(BookId.RUT)

        // Then
        assertEquals("40", dao.rows.value["book_finale_seen_ruth"]?.value)
        assertEquals(BookFinaleState.SEEN, observeState(BookId.RUT).first()?.finale)
    }

    @Test
    fun `GIVEN a book finished before the times were kept WHEN marking its finale as seen THEN it is seen`() = runTest {
        // Given
        prepareScenario(books = listOf(ruth(readChapter(1, null))))

        // When
        markSeen(BookId.RUT)

        // Then
        assertEquals("0", dao.rows.value["book_finale_seen_ruth"]?.value)
        assertEquals(BookFinaleState.SEEN, observeState(BookId.RUT).first()?.finale)
    }

    @Test
    fun `GIVEN an unfinished book WHEN marking its finale as seen THEN keeps nothing`() = runTest {
        // Given
        prepareScenario(books = listOf(ruth(readChapter(1, 10L), unreadChapter(2))))

        // When
        markSeen(BookId.RUT)

        // Then
        assertEquals(emptyList(), dao.localWrites)
    }

    @Test
    fun `GIVEN a book not stored WHEN marking its finale as seen THEN keeps nothing`() = runTest {
        // Given
        prepareScenario(books = emptyList())

        // When
        markSeen(BookId.RUT)

        // Then
        assertEquals(emptyList(), dao.localWrites)
    }

    @Test
    fun `GIVEN a finale seen WHEN a chapter is unmarked THEN the book is not finished`() = runTest {
        // Given
        prepareScenario(books = listOf(ruth(readChapter(1, 10L), readChapter(2, 20L))))
        markSeen(BookId.RUT)

        // When
        books.books.value = listOf(ruth(unreadChapter(1), readChapter(2, 20L)))

        // Then
        assertEquals(ruthState(0.5f, BookFinaleState.NOT_FINISHED), observeState(BookId.RUT).first())
    }

    @Test
    fun `GIVEN a finale seen and a chapter unmarked WHEN reading it again THEN the finale waits to be seen`() =
        runTest {
            // Given
            prepareScenario(books = listOf(ruth(readChapter(1, 10L), readChapter(2, 20L))))
            markSeen(BookId.RUT)
            books.books.value = listOf(ruth(unreadChapter(1), readChapter(2, 20L)))

            // When
            books.books.value = listOf(ruth(readChapter(1, 30L), readChapter(2, 20L)))

            // Then
            assertEquals(ruthState(1f, BookFinaleState.WAITING_TO_BE_SEEN), observeState(BookId.RUT).first())
        }

    @Test
    fun `GIVEN a book finished again WHEN marking its finale as seen THEN it is seen again`() = runTest {
        // Given
        prepareScenario(books = listOf(ruth(readChapter(1, 10L), readChapter(2, 20L))))
        markSeen(BookId.RUT)
        books.books.value = listOf(ruth(readChapter(1, 30L), readChapter(2, 20L)))

        // When
        markSeen(BookId.RUT)

        // Then
        assertEquals(ruthState(1f, BookFinaleState.SEEN), observeState(BookId.RUT).first())
    }

    @Test
    fun `GIVEN a finale seen on another device WHEN the chapters arrive later THEN it is still seen`() = runTest {
        // Given
        prepareScenario(
            books = listOf(ruth(unreadChapter(1), unreadChapter(2))),
            preferences = mapOf("book_finale_seen_ruth" to "20"),
        )
        observeState(BookId.RUT).first()
        books.books.value = listOf(ruth(readChapter(1, 10L), unreadChapter(2)))
        markSeen(BookId.RUT)

        // When
        books.books.value = listOf(ruth(readChapter(1, 10L), readChapter(2, 20L)))

        // Then
        assertEquals(ruthState(1f, BookFinaleState.SEEN), observeState(BookId.RUT).first())
        assertEquals(emptyList(), dao.localWrites)
    }

    @Test
    fun `GIVEN a book not stored WHEN observing its state THEN gives null`() = runTest {
        // Given
        prepareScenario(books = emptyList())

        // When
        val state = observeState(BookId.RUT).first()

        // Then
        assertNull(state)
    }

    @Test
    fun `GIVEN several books WHEN observing their states THEN each has its own`() = runTest {
        // Given
        val amos = bookModel(
            id = BookId.AMO,
            chapters = listOf(readChapter(1, 10L)),
        )
        prepareScenario(
            books = listOf(ruth(readChapter(1, 10L), unreadChapter(2)), amos),
            preferences = mapOf("book_finale_seen_amos" to "10"),
        )

        // When
        val states = observeStates().first()

        // Then
        assertEquals(
            mapOf(
                BookId.RUT to ruthState(0.5f, BookFinaleState.NOT_FINISHED),
                BookId.AMO to BookCoverState(
                    bookId = BookId.AMO,
                    readShare = 1f,
                    finale = BookFinaleState.SEEN,
                ),
            ),
            states,
        )
    }

    private fun ruth(vararg chapters: BookChapterModel): BookDataModel = bookModel(
        id = BookId.RUT,
        chapters = chapters.toList(),
    )

    private fun ruthState(
        readShare: Float,
        finale: BookFinaleState,
    ): BookCoverState = BookCoverState(
        bookId = BookId.RUT,
        readShare = readShare,
        finale = finale,
    )

    private fun prepareScenario(
        books: List<BookDataModel>,
        preferences: Map<String, String> = emptyMap(),
    ) {
        this.books = FakeBooksRepository(books)
        dao = FakeSyncedPreferenceDao(preferences)
        val finaleRepository = BookFinaleRepositoryImpl(
            syncedPreferenceDao = dao,
            getBookSlug = bookSlugs::getValue,
            findBookId = ::findTestBookId,
            currentTimestampProvider = { 5_000L },
        )
        markSeen = MarkBookFinaleSeenUseCase(
            booksRepository = this.books,
            finaleRepository = finaleRepository,
        )
        observeState = ObserveBookCoverStateUseCase(
            booksRepository = this.books,
            finaleRepository = finaleRepository,
            mapper = BookCoverStateMapper(),
        )
        observeStates = ObserveBookCoverStatesUseCase(
            booksRepository = this.books,
            finaleRepository = finaleRepository,
            mapper = BookCoverStateMapper(),
        )
    }
}
