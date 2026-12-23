package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.portugueseBookNames
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class BookSearchTest {
    private val books: List<BookDataModel> = mapOf(
        BookId.GEN to 50,
        BookId.JOS to 24,
        BookId.FIRST_SA to 31,
        BookId.SECOND_SA to 24,
        BookId.NEH to 13,
        BookId.JOB to 42,
        BookId.ISA to 66,
        BookId.JOL to 3,
        BookId.JON to 4,
        BookId.MAT to 28,
        BookId.JHN to 21,
        BookId.FIRST_JN to 5,
        BookId.SECOND_JN to 1,
        BookId.THIRD_JN to 1,
    ).map { (bookId, chapterCount) -> bookId.toBook(chapterCount) }
    private lateinit var bookSearch: BookSearch

    @BeforeTest
    fun setUp() {
        bookSearch = BookSearch(
            nameSearch = BookNameSearch(matchNames = MatchNamesUseCase()),
            findScripturePassages = FindScripturePassagesUseCase(),
        )
    }

    @Test
    fun `GIVEN a misspelled book with a chapter WHEN searching THEN corrects the name with that chapter`() {
        // Given
        val query = "Gnesis 2"

        // When
        val result = search(query)

        // Then
        assertEquals(
            BookSearchResult(
                ids = setOf(BookId.GEN),
                reference = passages(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumber = 2,
                    ),
                ),
                correction = NameMatchCorrection(
                    id = BookId.GEN,
                    alternatives = emptyList(),
                ),
                names = portugueseBookNames + (BookId.GEN to "Gênesis 2"),
                idsWithPassage = setOf(BookId.GEN),
                pinnedName = null,
                searchedText = "gnesis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled book with a verse WHEN searching THEN corrects the name with that verse`() {
        // Given
        val query = "gnesis 3:16"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    startVerse = 16,
                ),
            ),
            result.reference,
        )
        assertEquals("Gênesis 3:16", result.correctedName)
    }

    @Test
    fun `GIVEN a misspelled book with a verse range WHEN searching THEN corrects the name with that range`() {
        // Given
        val query = "gnesis 3:4-7"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    startVerse = 4,
                    endVerse = 7,
                ),
            ),
            result.reference,
        )
        assertEquals("Gênesis 3:4–7", result.correctedName)
    }

    @Test
    fun `GIVEN other separators after a misspelled book WHEN searching THEN finds the same verse`() {
        // Given
        val queries =
            listOf("gnesis 3,16", "gnesis 3.16", "gnesis 3 16", "gnesis. 3:16", "gnesis3:16", " gnesis 3:16: ")

        // When
        val correctedNames = queries.map { query -> search(query).correctedName }

        // Then
        assertEquals(queries.map { "Gênesis 3:16" }, correctedNames)
    }

    @Test
    fun `GIVEN a misspelled book with a separator after the chapter WHEN searching THEN finds the whole chapter`() {
        // Given
        val query = "gnesis 3:"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertEquals("Gênesis 3", result.correctedName)
    }

    @Test
    fun `GIVEN a misspelled numbered book WHEN searching THEN finds only that book`() {
        // Given
        val query = "1 jaoo 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.FIRST_JN,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertEquals(setOf(BookId.FIRST_JN), result.ids)
        assertEquals("1 João 3", result.correctedName)
    }

    @Test
    fun `GIVEN an ordinal word before a misspelled book WHEN searching THEN finds only that numbered book`() {
        // Given
        val queries = listOf("primeira jaoo 3", "1º jaoo 3", "First Jaoo 3")

        // When
        val results = queries.map(::search)

        // Then
        assertEquals(queries.map { setOf(BookId.FIRST_JN) }, results.map { result -> result.ids })
        assertEquals(queries.map { "1 João 3" }, results.map { result -> result.correctedName })
    }

    @Test
    fun `GIVEN a misspelled name without ordinal WHEN searching THEN finds every such book with the chapter`() {
        // Given
        val query = "jaoo 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.JHN,
                    chapterNumber = 3,
                ),
                passage(
                    bookId = BookId.FIRST_JN,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertEquals(setOf(BookId.JHN, BookId.FIRST_JN), result.ids)
        assertEquals("João 3", result.correctedName)
    }

    @Test
    fun `GIVEN a misspelled numbered book WHEN searching THEN suggests the other one with the chapter`() {
        // Given
        val query = "samuell 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.FIRST_SA,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertEquals("1 Samuel 3", result.correctedName)
        assertEquals(listOf("2 Samuel 3"), result.alternativeNames)
    }

    @Test
    fun `GIVEN names just as close WHEN searching THEN alternatives carry the chapter if they have it`() {
        // Given
        val query = "jao 10"

        // When
        val result = search(query)

        // Then
        assertEquals(
            listOf("Jó 10", "Josué 10", "Joel", "Jonas"),
            result.alternativeNames,
        )
        assertEquals("João 10", result.correctedName)
    }

    @Test
    fun `GIVEN a chapter only an alternative has WHEN searching THEN warns about the closest book`() {
        // Given
        val query = "jao 22"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.JHN,
                chapterNumber = 22,
                chapterCount = 21,
            ),
            result.reference,
        )
        assertEquals("João", result.correctedName)
        assertEquals(
            listOf("Jó 22", "Josué 22", "Joel", "Jonas"),
            result.alternativeNames,
        )
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching its label THEN finds only the passage of that book`() {
        // Given
        bookSearch.pin(BookId.JOB)
        val query = "Jó 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.JOB,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertEquals(setOf(BookId.JOB), result.ids)
        assertNull(result.correction)
        assertEquals("Jó", result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching its verse range label THEN finds only that range`() {
        // Given
        bookSearch.pin(BookId.JOB)
        val query = "Jó 3:4–7"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.JOB,
                    chapterNumber = 3,
                    startVerse = 4,
                    endVerse = 7,
                ),
            ),
            result.reference,
        )
    }

    @Test
    fun `GIVEN a pinned name with numbered books WHEN searching its label THEN keeps the numbered books`() {
        // Given
        bookSearch.pin(BookId.JHN)
        val query = "João 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.JHN,
                    chapterNumber = 3,
                ),
                passage(
                    bookId = BookId.FIRST_JN,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN a suggestion pinned then unpinned WHEN searching its label THEN goes back to the wide search`() {
        // Given
        bookSearch.pin(BookId.JOB)
        search("Jó 3")
        bookSearch.unpin()
        val query = "Jó 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            setOf(BookId.JOS, BookId.JOB, BookId.JOL, BookId.JON, BookId.JHN, BookId.FIRST_JN),
            result.ids,
        )
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a misspelled book without the chapter WHEN searching THEN corrects to the plain name`() {
        // Given
        val query = "gnesis 99"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.GEN,
                chapterNumber = 99,
                chapterCount = 50,
            ),
            result.reference,
        )
        assertEquals(setOf(BookId.GEN), result.ids)
        assertEquals("Gênesis", result.correctedName)
    }

    @Test
    fun `GIVEN a misspelled book without the verse WHEN searching THEN corrects to the plain name`() {
        // Given
        val query = "gnesis 3:99"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.GEN,
                chapterNumber = 3,
                verseNumber = 99,
                verseCount = VERSE_COUNT,
            ),
            result.reference,
        )
        assertEquals("Gênesis", result.correctedName)
    }

    @Test
    fun `GIVEN a chapter no book of a misspelled name has WHEN searching THEN warns about the closest book`() {
        // Given
        val query = "jaoo 99"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.JHN,
                chapterNumber = 99,
                chapterCount = 21,
            ),
            result.reference,
        )
        assertEquals(setOf(BookId.JHN), result.ids)
    }

    @Test
    fun `GIVEN part of a name with a chapter WHEN searching THEN finds the chapter without a correction`() {
        // Given
        val query = "nesis 2"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
            ),
            result.reference,
        )
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN part of several names without the verse WHEN searching THEN warns about one with the chapter`() {
        // Given
        val query = "ias 14:99"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.ISA,
                chapterNumber = 14,
                verseNumber = 99,
                verseCount = VERSE_COUNT,
            ),
            result.reference,
        )
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN a foreign abbreviation close to a name WHEN searching THEN finds the chapter uncorrected`() {
        // Given
        val query = "matt 5"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.MAT,
                    chapterNumber = 5,
                ),
            ),
            result.reference,
        )
        assertNull(result.correction)
        assertEquals(portugueseBookNames, result.names)
    }

    @Test
    fun `GIVEN a foreign name close to another book WHEN searching THEN finds the chapter uncorrected`() {
        // Given
        val query = "john 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            passages(
                passage(
                    bookId = BookId.JHN,
                    chapterNumber = 3,
                ),
                passage(
                    bookId = BookId.FIRST_JN,
                    chapterNumber = 3,
                ),
            ),
            result.reference,
        )
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN an exact abbreviation without the chapter WHEN searching THEN warns about it uncorrected`() {
        // Given
        val query = "matt 99"

        // When
        val result = search(query)

        // Then
        assertEquals(
            ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.MAT,
                chapterNumber = 99,
                chapterCount = 28,
            ),
            result.reference,
        )
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN a misspelled book without a chapter WHEN searching THEN corrects it without a reference`() {
        // Given
        val query = "gnesis"

        // When
        val result = search(query)

        // Then
        assertEquals(
            BookSearchResult(
                ids = setOf(BookId.GEN),
                reference = null,
                correction = NameMatchCorrection(
                    id = BookId.GEN,
                    alternatives = emptyList(),
                ),
                names = portugueseBookNames,
                idsWithPassage = emptySet(),
                pinnedName = null,
                searchedText = "gnesis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN one letter found inside many names WHEN searching with a verse THEN finds nothing`() {
        // Given
        val query = "u 3:1"

        // When
        val result = search(query)

        // Then
        assertTrue(result.ids.isEmpty())
        assertNull(result.reference)
    }

    @Test
    fun `GIVEN a book far from every name WHEN searching with a chapter THEN finds nothing`() {
        // Given
        val query = "banana 3"

        // When
        val result = search(query)

        // Then
        assertEquals(
            BookSearchResult(
                ids = emptySet(),
                reference = null,
                correction = null,
                names = portugueseBookNames,
                idsWithPassage = emptySet(),
                pinnedName = null,
                searchedText = "banana",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN books not loaded yet WHEN searching a misspelled reference THEN gives the plain name result`() {
        // Given
        val query = "gnesis 2"

        // When
        val result = search(
            query = query,
            books = emptyList(),
        )

        // Then
        assertEquals(
            BookSearchResult(
                ids = setOf(BookId.GEN),
                reference = null,
                correction = NameMatchCorrection(
                    id = BookId.GEN,
                    alternatives = emptyList(),
                ),
                names = portugueseBookNames,
                idsWithPassage = emptySet(),
                pinnedName = null,
                searchedText = "gnesis",
            ),
            result,
        )
    }

    private fun search(
        query: String,
        books: List<BookDataModel> = this.books,
    ): BookSearchResult = bookSearch.search(
        query = query,
        names = portugueseBookNames,
        books = books,
        allNames = portugueseBookNames,
    )

    private val BookSearchResult.correctedName: String?
        get() = correction?.let { safeCorrection -> names[safeCorrection.id] }

    private val BookSearchResult.alternativeNames: List<String?>
        get() = correction?.alternatives.orEmpty().map(names::get)

    private fun passages(vararg passages: ScripturePassage): ScriptureReferenceSearch =
        ScriptureReferenceSearch.Passages(passages.toList())

    private fun passage(
        bookId: BookId,
        chapterNumber: Int,
        startVerse: Int? = null,
        endVerse: Int? = null,
    ): ScripturePassage = ScripturePassage(
        bookId = bookId,
        chapterNumber = chapterNumber,
        startVerse = startVerse,
        endVerse = endVerse,
        isChapterRead = false,
    )

    private fun BookId.toBook(chapterCount: Int): BookDataModel = BookDataModel(
        id = this,
        chapters = (1..chapterCount).map { chapterNumber ->
            BookChapterModel(
                number = chapterNumber,
                verses = (1..VERSE_COUNT).map { verseNumber ->
                    VerseModel(
                        number = verseNumber,
                        isRead = false,
                    )
                },
                isRead = false,
                readUpdatedAt = null,
            )
        },
        isRead = false,
        isFavorite = false,
    )

    private companion object {
        const val VERSE_COUNT = 40
    }
}
