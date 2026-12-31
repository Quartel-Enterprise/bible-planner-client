package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.toTitle
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.fixture.bookModel
import com.quare.bibleplanner.core.covers.fixture.readChapter
import com.quare.bibleplanner.core.covers.fixture.unreadChapter
import com.quare.bibleplanner.core.covers.testing.FakeBookFinaleRepository
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveCoverPassagesUseCaseTest {
    private val judges = BookCoverVerses(
        scene = listOf(verses(6, 36..38)),
        finale = listOf(verses(6, 39..40)),
    )
    private val ruth = BookCoverVerses(
        scene = listOf(verses(3, 15..17)),
        finale = listOf(verses(4, 17..22)),
    )
    private val amos = BookCoverVerses(
        scene = listOf(verses(1, 1..1)),
        finale = listOf(verses(5, 24..24), verses(5, 8..8)),
    )
    private lateinit var isEnabled: MutableStateFlow<Boolean>
    private lateinit var finaleRepository: FakeBookFinaleRepository
    private lateinit var repository: FakeCoverRepository
    private lateinit var observePassages: ObserveCoverPassagesUseCase

    @Test
    fun `GIVEN the finale of Judges seen WHEN observing its passages THEN joins the two that touch`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.JDG,
            verses = judges,
            isFinaleSeen = true,
        )

        // When
        val passages = observePassages(BookId.JDG).first()

        // Then
        assertEquals(listOf(passage(BookId.JDG, verses(6, 36..40))), passages)
    }

    @Test
    fun `GIVEN the finale of Ruth seen WHEN observing its passages THEN gives both in order`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = ruth,
            isFinaleSeen = true,
        )

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(listOf(passage(BookId.RUT, verses(3, 15..17)), passage(BookId.RUT, verses(4, 17..22))), passages)
    }

    @Test
    fun `GIVEN the finale of Amos seen WHEN observing its passages THEN each single verse has no end`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.AMO,
            verses = amos,
            isFinaleSeen = true,
        )

        // When
        val passages = observePassages(BookId.AMO).first()

        // Then
        assertEquals(
            listOf(
                passage(BookId.AMO, verses(1, 1..1)),
                passage(BookId.AMO, verses(5, 8..8)),
                passage(BookId.AMO, verses(5, 24..24)),
            ),
            passages,
        )
        assertEquals(listOf("Amos 1:1", "Amos 5:8", "Amos 5:24"), passages.map { it.toTitle("Amos") })
    }

    @Test
    fun `GIVEN a finale waiting to be seen WHEN observing the passages THEN gives only the scene`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = ruth,
            isFinaleSeen = false,
        )

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(listOf(passage(BookId.RUT, verses(3, 15..17))), passages)
    }

    @Test
    fun `GIVEN the passages observed WHEN the finale is seen THEN adds its own`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = ruth,
            isFinaleSeen = false,
        )
        val emissions = mutableListOf<List<ScripturePassage>>()
        backgroundScope.launch { observePassages(BookId.RUT).collect(emissions::add) }
        runCurrent()

        // When
        finaleRepository.seenCompletions.value = mapOf(BookId.RUT to COMPLETED_AT)
        runCurrent()

        // Then
        assertEquals(listOf(1, 2), emissions.map { it.size })
    }

    @Test
    fun `GIVEN one of the chapters read WHEN observing the passages THEN tells which one`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = ruth.copy(scene = ruth.scene + ruth.finale),
            isFinaleSeen = false,
            chapters = listOf(readChapter(3, 10L), unreadChapter(4)),
        )

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(listOf(3 to true, 4 to false), passages.map { it.chapterNumber to it.isChapterRead })
    }

    @Test
    fun `GIVEN no index yet WHEN observing the passages THEN gives none`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = null,
            isFinaleSeen = true,
        )

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(emptyList(), passages)
    }

    @Test
    fun `GIVEN a book not stored yet WHEN observing its passages THEN gives none`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.AMO,
            verses = ruth,
            isFinaleSeen = false,
        )

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(emptyList(), passages)
    }

    @Test
    fun `GIVEN the covers turned off WHEN observing the passages THEN gives none`() = runTest {
        // Given
        prepareScenario(
            bookId = BookId.RUT,
            verses = ruth,
            isFinaleSeen = true,
        )
        isEnabled.value = false

        // When
        val passages = observePassages(BookId.RUT).first()

        // Then
        assertEquals(emptyList(), passages)
        assertEquals(emptyList(), repository.observedVerses)
    }

    private fun verses(
        chapter: Int,
        range: IntRange,
    ): CoverVerses = CoverVerses(
        chapterNumber = chapter,
        startVerse = range.first,
        endVerse = range.last,
    )

    // Why: a single verse has no end.
    private fun passage(
        bookId: BookId,
        verses: CoverVerses,
    ): ScripturePassage = ScripturePassage(
        bookId = bookId,
        chapterNumber = verses.chapterNumber,
        startVerse = verses.startVerse,
        endVerse = if (verses.endVerse == verses.startVerse) null else verses.endVerse,
        isChapterRead = false,
    )

    private fun prepareScenario(
        bookId: BookId,
        verses: BookCoverVerses?,
        isFinaleSeen: Boolean,
        chapters: List<BookChapterModel> = listOf(readChapter(FIRST_CHAPTER, COMPLETED_AT)),
    ) {
        isEnabled = MutableStateFlow(true)
        finaleRepository = FakeBookFinaleRepository()
        if (isFinaleSeen) finaleRepository.seenCompletions.value = mapOf(bookId to COMPLETED_AT)
        repository = FakeCoverRepository().also { it.verses.value = verses }
        observePassages = ObserveCoverPassagesUseCase(
            observeCoversEnabled = { isEnabled },
            coverRepository = repository,
            booksRepository = FakeBooksRepository(
                listOf(
                    bookModel(
                        id = bookId,
                        chapters = chapters,
                    ),
                ),
            ),
            finaleRepository = finaleRepository,
            getCoverPassages = GetCoverPassagesUseCase(
                getBookCoverState = GetBookCoverStateUseCase(BookCoverStateMapper()),
                versesJoiner = CoverVersesJoiner(),
            ),
        )
    }

    private companion object {
        const val COMPLETED_AT = 10L

        // Why: outside the passages of the tests, whose chapters then count as unread.
        const val FIRST_CHAPTER = 99
    }
}
