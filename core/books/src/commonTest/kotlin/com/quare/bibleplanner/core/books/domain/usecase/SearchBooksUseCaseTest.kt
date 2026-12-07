package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.core.books.domain.model.BookSearchResult
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class SearchBooksUseCaseTest {
    private val searchBooks = SearchBooksUseCase()
    private val portugueseJoBooks = listOf(
        BookId.JOS,
        BookId.JOB,
        BookId.JOL,
        BookId.JON,
        BookId.JHN,
        BookId.FIRST_JN,
        BookId.SECOND_JN,
        BookId.THIRD_JN,
    )
    private val portugueseJoaoBooks = listOf(
        BookId.JHN,
        BookId.FIRST_JN,
        BookId.SECOND_JN,
        BookId.THIRD_JN,
    )

    @Test
    fun `GIVEN an empty query WHEN searching THEN returns every book without correction`() {
        // Given
        val query = ""

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(BookId.entries), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query of only spaces WHEN searching THEN returns every book without correction`() {
        // Given
        val query = "   "

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(BookId.entries), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN the names in reverse order WHEN searching with a blank query THEN returns every book in Bible order`() {
        // Given
        val reversedNames = englishBookNames.entries.reversed().associate { it.key to it.value }

        // When
        val result = searchBooks(
            query = "",
            bookNames = reversedNames,
        )

        // Then
        assertEquals(BookId.entries, result.bookIds)
    }

    @Test
    fun `GIVEN the names in reverse order WHEN searching jo THEN returns the matches in Bible order`() {
        // Given
        val reversedNames = portugueseBookNames.entries.reversed().associate { it.key to it.value }

        // When
        val result = searchBooks(
            query = "jo",
            bookNames = reversedNames,
        )

        // Then
        assertEquals(noCorrection(portugueseJoBooks), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN the Portuguese names WHEN searching jo THEN returns every name containing it without correction`() {
        // Given
        val query = "jo"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(portugueseJoBooks), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query in upper case WHEN searching THEN ignores the case`() {
        // Given
        val query = "GEN"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN an accented name WHEN searching without the accent THEN finds the book`() {
        // Given
        val query = "genesis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query typed with accents WHEN searching THEN finds the book`() {
        // Given
        val query = "Gênesis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query with accents WHEN searching names without them THEN finds the book`() {
        // Given
        val query = "Génesis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query with a trailing space WHEN searching THEN ignores the space`() {
        // Given
        val query = "gen "

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query with extra spaces between words WHEN searching THEN collapses them`() {
        // Given
        val query = "  song   of  "

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.SNG)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query with punctuation WHEN searching THEN ignores the punctuation`() {
        // Given
        val query = "1.João!"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.FIRST_JN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a numbered book WHEN searching its exact name THEN returns only that book`() {
        // Given
        val query = "1 joao"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.FIRST_JN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a name shared by numbered books WHEN searching it THEN returns all of them`() {
        // Given
        val query = "joao"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(portugueseJoaoBooks), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a multi-word name WHEN searching all its words THEN finds the book`() {
        // Given
        val query = "Song of Songs"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.SNG)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a text contained in one name and one typo from another WHEN searching THEN the exact match wins`() {
        // Given
        // Why: "jon" is inside "Jonah" and a single letter away from "John".
        val query = "jon"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.JON)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a sound-alike typo WHEN searching genezis THEN corrects to Genesis alone without alternatives`() {
        // Given
        val query = "genezis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(corrected(bookId = BookId.GEN), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a missing last letter WHEN searching exodu THEN corrects to Exodo`() {
        // Given
        val query = "exodu"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.EXO,
            bookIds = listOf(BookId.EXO),
            result = result,
        )
    }

    @Test
    fun `GIVEN a soft c typed for s WHEN searching apocalipce THEN corrects to Apocalipse`() {
        // Given
        val query = "apocalipce"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.REV,
            bookIds = listOf(BookId.REV),
            result = result,
        )
    }

    @Test
    fun `GIVEN a missing letter WHEN searching gensis THEN corrects to Genesis`() {
        // Given
        val query = "gensis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.GEN,
            bookIds = listOf(BookId.GEN),
            result = result,
        )
    }

    @Test
    fun `GIVEN an extra letter WHEN searching genesiss THEN corrects to Genesis`() {
        // Given
        val query = "genesiss"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.GEN,
            bookIds = listOf(BookId.GEN),
            result = result,
        )
    }

    @Test
    fun `GIVEN a wrong letter WHEN searching genasis THEN corrects to Genesis`() {
        // Given
        val query = "genasis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.GEN,
            bookIds = listOf(BookId.GEN),
            result = result,
        )
    }

    @Test
    fun `GIVEN two neighbour letters swapped WHEN searching exdous THEN corrects to Exodus`() {
        // Given
        val query = "exdous"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.EXO,
            bookIds = listOf(BookId.EXO),
            result = result,
        )
    }

    @Test
    fun `GIVEN a misspelled beginning of a name WHEN searching levitc THEN corrects to Levitico`() {
        // Given
        val query = "levitc"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.LEV,
            bookIds = listOf(BookId.LEV),
            result = result,
        )
    }

    @Test
    fun `GIVEN a misspelled beginning of a long name WHEN searching deutro THEN corrects to Deuteronomy`() {
        // Given
        val query = "deutro"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.DEU,
            bookIds = listOf(BookId.DEU),
            result = result,
        )
    }

    @Test
    fun `GIVEN jao in Portuguese WHEN searching THEN corrects to Joao with every numbered Joao`() {
        // Given
        val query = "jao"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.JHN,
            bookIds = portugueseJoaoBooks,
            result = result,
        )
    }

    @Test
    fun `GIVEN jao in Portuguese WHEN searching THEN offers every equally close book outside the results`() {
        // Given
        val query = "jao"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        // Why: Jo, Josue, Joel and Jonas are all one edit away; the whole name Jo ranks first, then the beginnings.
        assertEquals(listOf(BookId.JOB, BookId.JOS, BookId.JOL, BookId.JON), result.correction?.alternatives)
    }

    @Test
    fun `GIVEN a typo in a numbered book WHEN searching 1 jao THEN corrects to 1 Joao only`() {
        // Given
        val query = "1 jao"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.FIRST_JN,
            bookIds = listOf(BookId.FIRST_JN),
            result = result,
        )
    }

    @Test
    fun `GIVEN a typo in a multi-word name WHEN searching song of sngs THEN corrects to Song of Songs`() {
        // Given
        val query = "song of sngs"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.SNG,
            bookIds = listOf(BookId.SNG),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Spanish names WHEN searching apocalipcis THEN corrects to Apocalipsis`() {
        // Given
        val query = "apocalipcis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = spanishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.REV,
            bookIds = listOf(BookId.REV),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Spanish names WHEN searching santyago THEN corrects to Santiago`() {
        // Given
        val query = "santyago"

        // When
        val result = searchBooks(
            query = query,
            bookNames = spanishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.JAS,
            bookIds = listOf(BookId.JAS),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Spanish names WHEN searching an accented name without accents THEN finds the book`() {
        // Given
        val query = "nehemias"

        // When
        val result = searchBooks(
            query = query,
            bookNames = spanishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.NEH)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN two letters one edit from a name WHEN searching jb THEN returns nothing without correction`() {
        // Given
        val query = "jb"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN three letters one edit from a name WHEN searching jbo THEN corrects to Job`() {
        // Given
        val query = "jbo"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.JOB,
            bookIds = listOf(BookId.JOB),
            result = result,
        )
    }

    @Test
    fun `GIVEN three letters two edits from every name WHEN searching THEN returns nothing without correction`() {
        // Given
        val query = "jxq"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN four letters one edit from a name WHEN searching amis THEN corrects to Amos`() {
        // Given
        val query = "amis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.AMO,
            bookIds = listOf(BookId.AMO),
            result = result,
        )
    }

    @Test
    fun `GIVEN four letters two edits from every name WHEN searching THEN returns nothing without correction`() {
        // Given
        val query = "amxq"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN seven letters two edits from a name WHEN searching rumanus THEN corrects to Romans`() {
        // Given
        val query = "rumanus"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(BookId.ROM, result.correction?.bookId)
    }

    @Test
    fun `GIVEN seven letters three edits from every name WHEN searching THEN returns nothing without correction`() {
        // Given
        val query = "gxnxqis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN eight letters three edits from a name WHEN searching genxqwis THEN corrects to Genesis`() {
        // Given
        val query = "genxqwis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertCorrectedTo(
            bookId = BookId.GEN,
            bookIds = listOf(BookId.GEN),
            result = result,
        )
    }

    @Test
    fun `GIVEN a text far from every name WHEN searching xyzw THEN returns nothing without correction`() {
        // Given
        val query = "xyzw"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a word far from every name WHEN searching banana THEN returns nothing without correction`() {
        // Given
        val query = "banana"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN no book names WHEN searching a blank query THEN returns nothing without correction`() {
        // Given
        val bookNames = emptyMap<BookId, String>()

        // When
        val result = searchBooks(
            query = "",
            bookNames = bookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN no book names WHEN searching a typo THEN returns nothing without correction`() {
        // Given
        val bookNames = emptyMap<BookId, String>()

        // When
        val result = searchBooks(
            query = "genezis",
            bookNames = bookNames,
        )

        // Then
        assertNull(result.correction)
        assertEquals(emptyList(), result.bookIds)
    }

    @Test
    fun `GIVEN a query of only punctuation WHEN searching THEN returns nothing without correction`() {
        // Given
        val query = "?!"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(emptyList()), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a typo of a short name contained in others WHEN searching jbo in Portuguese THEN shows only Jo`() {
        // Given
        val query = "jbo"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(listOf(BookId.JOB), result.bookIds)
        assertEquals(BookId.JOB, result.correction?.bookId)
    }

    @Test
    fun `GIVEN a numbered name typed without its space WHEN searching 1john THEN matches it exactly`() {
        // Given
        val query = "1john"

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.FIRST_JN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a name typed with a combining accent WHEN searching THEN matches it exactly`() {
        // Given
        val query = "Ge\u0302nesis"

        // When
        val result = searchBooks(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(noCorrection(listOf(BookId.GEN)), result.withoutSearchedText())
    }

    @Test
    fun `GIVEN a query with case and punctuation WHEN searching THEN reports the text it compared`() {
        // Given
        val query = " Gen. "

        // When
        val result = searchBooks(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals("gen", result.searchedText)
    }

    private fun noCorrection(bookIds: List<BookId>): BookSearchResult = BookSearchResult(
        bookIds = bookIds,
        correction = null,
        searchedText = "",
    )

    private fun corrected(bookId: BookId): BookSearchResult = BookSearchResult(
        bookIds = listOf(bookId),
        correction = BookSearchCorrection(
            bookId = bookId,
            alternatives = emptyList(),
        ),
        searchedText = "",
    )

    // Why: most cases are about which books come back, so they leave the normalized query out of the comparison.
    private fun BookSearchResult.withoutSearchedText(): BookSearchResult = copy(searchedText = "")

    private fun assertCorrectedTo(
        bookId: BookId,
        bookIds: List<BookId>,
        result: BookSearchResult,
    ) {
        assertEquals(bookId, result.correction?.bookId)
        assertEquals(bookIds, result.bookIds)
    }
}
