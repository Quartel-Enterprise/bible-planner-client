package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class FindScripturePassagesUseCaseTest {
    private val useCase = FindScripturePassagesUseCase()
    private val chapterCounts: Map<BookId, Int> = mapOf(
        BookId.GEN to 50,
        BookId.EXO to 40,
        BookId.LEV to 27,
        BookId.NUM to 36,
        BookId.DEU to 34,
        BookId.JOS to 24,
        BookId.JDG to 21,
        BookId.RUT to 4,
        BookId.FIRST_SA to 31,
        BookId.SECOND_SA to 24,
        BookId.FIRST_KI to 22,
        BookId.SECOND_KI to 25,
        BookId.FIRST_CH to 29,
        BookId.SECOND_CH to 36,
        BookId.EZR to 10,
        BookId.NEH to 13,
        BookId.EST to 10,
        BookId.JOB to 42,
        BookId.PSA to 150,
        BookId.PRO to 31,
        BookId.ECC to 12,
        BookId.SNG to 8,
        BookId.ISA to 66,
        BookId.JER to 52,
        BookId.LAM to 5,
        BookId.EZK to 48,
        BookId.DAN to 12,
        BookId.HOS to 14,
        BookId.JOL to 3,
        BookId.AMO to 9,
        BookId.OBA to 1,
        BookId.JON to 4,
        BookId.MIC to 7,
        BookId.NAM to 3,
        BookId.HAB to 3,
        BookId.ZEP to 3,
        BookId.HAG to 2,
        BookId.ZEC to 14,
        BookId.MAL to 4,
        BookId.MAT to 28,
        BookId.MRK to 16,
        BookId.LUK to 24,
        BookId.JHN to 21,
        BookId.ACT to 28,
        BookId.ROM to 16,
        BookId.FIRST_CO to 16,
        BookId.SECOND_CO to 13,
        BookId.GAL to 6,
        BookId.EPH to 6,
        BookId.PHP to 4,
        BookId.COL to 4,
        BookId.FIRST_TH to 5,
        BookId.SECOND_TH to 3,
        BookId.FIRST_TI to 6,
        BookId.SECOND_TI to 4,
        BookId.TIT to 3,
        BookId.PHM to 1,
        BookId.HEB to 13,
        BookId.JAS to 5,
        BookId.FIRST_PE to 5,
        BookId.SECOND_PE to 3,
        BookId.FIRST_JN to 5,
        BookId.SECOND_JN to 1,
        BookId.THIRD_JN to 1,
        BookId.JUD to 1,
        BookId.REV to 22,
    )

    private val portugueseBookNames: Map<BookId, String> = mapOf(
        BookId.GEN to "Gênesis",
        BookId.EXO to "Êxodo",
        BookId.LEV to "Levítico",
        BookId.NUM to "Números",
        BookId.DEU to "Deuteronômio",
        BookId.JOS to "Josué",
        BookId.JDG to "Juízes",
        BookId.RUT to "Rute",
        BookId.FIRST_SA to "1 Samuel",
        BookId.SECOND_SA to "2 Samuel",
        BookId.FIRST_KI to "1 Reis",
        BookId.SECOND_KI to "2 Reis",
        BookId.FIRST_CH to "1 Crônicas",
        BookId.SECOND_CH to "2 Crônicas",
        BookId.EZR to "Esdras",
        BookId.NEH to "Neemias",
        BookId.EST to "Ester",
        BookId.JOB to "Jó",
        BookId.PSA to "Salmos",
        BookId.PRO to "Provérbios",
        BookId.ECC to "Eclesiastes",
        BookId.SNG to "Cantares",
        BookId.ISA to "Isaías",
        BookId.JER to "Jeremias",
        BookId.LAM to "Lamentações",
        BookId.EZK to "Ezequiel",
        BookId.DAN to "Daniel",
        BookId.HOS to "Oséias",
        BookId.JOL to "Joel",
        BookId.AMO to "Amós",
        BookId.OBA to "Obadias",
        BookId.JON to "Jonas",
        BookId.MIC to "Miquéias",
        BookId.NAM to "Naum",
        BookId.HAB to "Habacuque",
        BookId.ZEP to "Sofonias",
        BookId.HAG to "Ageu",
        BookId.ZEC to "Zacarias",
        BookId.MAL to "Malaquias",
        BookId.MAT to "Mateus",
        BookId.MRK to "Marcos",
        BookId.LUK to "Lucas",
        BookId.JHN to "João",
        BookId.ACT to "Atos",
        BookId.ROM to "Romanos",
        BookId.FIRST_CO to "1 Coríntios",
        BookId.SECOND_CO to "2 Coríntios",
        BookId.GAL to "Gálatas",
        BookId.EPH to "Efésios",
        BookId.PHP to "Filipenses",
        BookId.COL to "Colossenses",
        BookId.FIRST_TH to "1 Tessalonicenses",
        BookId.SECOND_TH to "2 Tessalonicenses",
        BookId.FIRST_TI to "1 Timóteo",
        BookId.SECOND_TI to "2 Timóteo",
        BookId.TIT to "Tito",
        BookId.PHM to "Filémon",
        BookId.HEB to "Hebreus",
        BookId.JAS to "Tiago",
        BookId.FIRST_PE to "1 Pedro",
        BookId.SECOND_PE to "2 Pedro",
        BookId.FIRST_JN to "1 João",
        BookId.SECOND_JN to "2 João",
        BookId.THIRD_JN to "3 João",
        BookId.JUD to "Judas",
        BookId.REV to "Apocalipse",
    )

    private lateinit var books: List<BookDataModel>

    @Test
    fun `GIVEN a book and chapter with a comma before the verse WHEN finding THEN returns that verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("Gênesis 3,4")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 4,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an abbreviation with a colon before the verse WHEN finding THEN returns that verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("Gn 3:4")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 4,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a space between chapter and verse WHEN finding THEN returns that verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 1 13")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 1,
                startVerse = 13,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a numbered book with a dot before the verse WHEN finding THEN returns that verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("1 jo 3.16")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a book and chapter only WHEN finding THEN returns the whole chapter`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a verse range with a hyphen WHEN finding THEN returns the start and end verses`() {
        // Given
        prepareScenario()

        // When
        val result = find("1 Coríntios 13,4-7")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_CO,
                chapterNumber = 13,
                startVerse = 4,
                endVerse = 7,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a verse range with an en dash WHEN finding THEN returns the start and end verses`() {
        // Given
        prepareScenario()

        // When
        val result = find("1 Coríntios 13,4–7")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_CO,
                chapterNumber = 13,
                startVerse = 4,
                endVerse = 7,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a verse range ending before its start WHEN finding THEN keeps only the start verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 3:7-4")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 7,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a verse range ending on its start WHEN finding THEN keeps only the start verse`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 3:7-7")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 7,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a verse range ending past the last verse WHEN finding THEN clamps the end to the last verse`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.FIRST_CO to 13 to 13))

        // When
        val result = find("1 Co 13:4-20")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_CO,
                chapterNumber = 13,
                startVerse = 4,
                endVerse = 13,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a book name without accents WHEN finding THEN matches the accented name`() {
        // Given
        prepareScenario()

        // When
        val result = find("genesis 1")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a book name in upper case WHEN finding THEN ignores the case`() {
        // Given
        prepareScenario()

        // When
        val result = find("GÊNESIS 1")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN extra spaces around and inside the reference WHEN finding THEN ignores them`() {
        // Given
        prepareScenario()

        // When
        val result = find("  gn   3  :  4  ")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 4,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an English abbreviation WHEN finding THEN matches the book`() {
        // Given
        prepareScenario()

        // When
        val result = find("Gen 1")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an English name and Portuguese names WHEN finding THEN matches the book and its numbered letter`() {
        // Given
        prepareScenario()

        // When
        val result = find("John 3:16")

        // Then
        assertPassages(
            passage(
                bookId = BookId.JHN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a Spanish name and Portuguese names WHEN finding THEN matches the book and its numbered letter`() {
        // Given
        prepareScenario()

        // When
        val result = find("Juan 3:16")

        // Then
        assertPassages(
            passage(
                bookId = BookId.JHN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN Spanish names WHEN finding the Portuguese abbreviation of John THEN matches Job John and 1 John`() {
        // Given
        prepareScenario()

        // When
        val result = useCase(
            query = "Jo 3:16",
            books = books,
            bookNames = mapOf(
                BookId.JHN to "Juan",
                BookId.FIRST_JN to "1 Juan",
            ),
        )

        // Then
        assertPassages(
            passage(
                bookId = BookId.JOB,
                chapterNumber = 3,
                startVerse = 16,
            ),
            passage(
                bookId = BookId.JHN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
                startVerse = 16,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an abbreviation of a numbered book without its ordinal WHEN finding THEN matches every volume`() {
        // Given
        prepareScenario()

        // When
        val result = find("sm 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_SA,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.SECOND_SA,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Portuguese abbreviation of Psalms WHEN finding THEN matches Psalms`() {
        // Given
        prepareScenario()

        // When
        val result = find("Sl 23")

        // Then
        assertPassages(
            passage(
                bookId = BookId.PSA,
                chapterNumber = 23,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN the English abbreviation of Psalms WHEN finding THEN matches Psalms`() {
        // Given
        prepareScenario()

        // When
        val result = find("Ps 23")

        // Then
        assertPassages(
            passage(
                bookId = BookId.PSA,
                chapterNumber = 23,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a leading digit without a space WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("1jo 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a Portuguese ordinal word WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("primeira João 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an English ordinal word WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("first John 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a Spanish ordinal word WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("primera Juan 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an ordinal indicator after the digit WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("1ª João 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a Spanish ordinal suffix after the digit WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("1ra Juan 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an ordinal indicator touching the name WHEN finding THEN matches only that numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("1ºJoão 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a reference ending in a separator WHEN finding THEN returns what was typed before it`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 3:4-")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 4,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a book name with decomposed accents WHEN finding THEN matches the accented name`() {
        // Given
        prepareScenario()

        // When
        val result = find("Gênesis 1")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Roman numeral I WHEN finding THEN matches the first numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("I Co 13")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_CO,
                chapterNumber = 13,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN the Roman numeral II WHEN finding THEN matches the second numbered book`() {
        // Given
        prepareScenario()

        // When
        val result = find("II Reis 2")

        // Then
        assertPassages(
            passage(
                bookId = BookId.SECOND_KI,
                chapterNumber = 2,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN an ordinal and a name shared by numbered books WHEN finding THEN leaves out the other numbered books`() {
        // Given
        prepareScenario()

        // When
        val result = find("2 jo 1")

        // Then
        assertPassages(
            passage(
                bookId = BookId.SECOND_JN,
                chapterNumber = 1,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a name start shared by several books WHEN finding THEN lists every existing passage in Bible order`() {
        // Given
        prepareScenario()

        // When
        val result = find("jo 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.JOS,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.JOB,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.JOL,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.JON,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.JHN,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a name typed without ordinal WHEN finding THEN also matches the numbered books by their base name`() {
        // Given
        prepareScenario()

        // When
        val result = find("samuel 3")

        // Then
        assertPassages(
            passage(
                bookId = BookId.FIRST_SA,
                chapterNumber = 3,
            ),
            passage(
                bookId = BookId.SECOND_SA,
                chapterNumber = 3,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a matched book without the verse WHEN finding THEN leaves it out of the passages`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.JON to 3 to 10))

        // When
        val result = find("jo 3:15")

        // Then
        assertPassages(
            passage(
                bookId = BookId.JOS,
                chapterNumber = 3,
                startVerse = 15,
            ),
            passage(
                bookId = BookId.JOB,
                chapterNumber = 3,
                startVerse = 15,
            ),
            passage(
                bookId = BookId.JOL,
                chapterNumber = 3,
                startVerse = 15,
            ),
            passage(
                bookId = BookId.JHN,
                chapterNumber = 3,
                startVerse = 15,
            ),
            passage(
                bookId = BookId.FIRST_JN,
                chapterNumber = 3,
                startVerse = 15,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN a chapter past the last WHEN finding THEN returns chapter not found with the chapter count`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 51")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.GEN,
                chapterNumber = 51,
                chapterCount = 50,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN chapter 0 WHEN finding THEN returns chapter not found`() {
        // Given
        prepareScenario()

        // When
        val result = find("gn 0")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.GEN,
                chapterNumber = 0,
                chapterCount = 50,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a verse past the last of the chapter WHEN finding THEN returns verse not found with the verse count`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.GEN to 1 to 31))

        // When
        val result = find("gn 1:32")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.GEN,
                chapterNumber = 1,
                verseNumber = 32,
                verseCount = 31,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN verse 0 WHEN finding THEN returns verse not found`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.GEN to 1 to 31))

        // When
        val result = find("gn 1:0")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.GEN,
                chapterNumber = 1,
                verseNumber = 0,
                verseCount = 31,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range starting past the last verse WHEN finding THEN returns verse not found`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.GEN to 1 to 31))

        // When
        val result = find("gn 1:40-45")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.GEN,
                chapterNumber = 1,
                verseNumber = 40,
                verseCount = 31,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN several books without the chapter WHEN finding THEN returns chapter not found for the longest`() {
        // Given
        prepareScenario()

        // When
        val result = find("jo 50")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.JOB,
                chapterNumber = 50,
                chapterCount = 42,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN several books without the verse WHEN finding THEN returns verse not found for the longest`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.JOB to 1 to 22))

        // When
        val result = find("jo 1:99")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.JOB,
                chapterNumber = 1,
                verseNumber = 99,
                verseCount = 22,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN only a later book has the chapter WHEN finding a missing verse THEN returns verse not found for it`() {
        // Given
        prepareScenario(verseCounts = mapOf(BookId.JOB to 30 to 31))

        // When
        val result = find("jo 30:99")

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.JOB,
                chapterNumber = 30,
                verseNumber = 99,
                verseCount = 31,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN another language alias adds a shorter book WHEN the chapter is missing THEN names the longer`() {
        // Given
        prepareScenario()

        // When
        val result = useCase(
            query = "Jn 22",
            books = books,
            bookNames = mapOf(
                BookId.JON to "Jonah",
                BookId.JHN to "John",
            ),
        )

        // Then
        assertEquals(
            expected = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.JHN,
                chapterNumber = 22,
                chapterCount = 21,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN the same names twice WHEN finding THEN gives the same passages`() {
        // Given
        prepareScenario()

        // When
        val first = find("jo 3")
        val second = find("jo 3")

        // Then
        assertEquals(
            expected = first,
            actual = second,
        )
    }

    @Test
    fun `GIVEN a read chapter WHEN finding it THEN marks the passage as read`() {
        // Given
        prepareScenario(readChapters = setOf(BookId.GEN to 3))

        // When
        val result = find("gn 3:4")

        // Then
        assertPassages(
            passage(
                bookId = BookId.GEN,
                chapterNumber = 3,
                startVerse = 4,
                isChapterRead = true,
            ),
            result = result,
        )
    }

    @Test
    fun `GIVEN only a book name WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("gênesis")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN only a numbered book name WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("1 joão")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN only numbers WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("3:16")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN an unknown book WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("xyz 3")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN an empty text WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a blank text WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("   ")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a chapter range WHEN finding THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val result = find("joão 3-4")

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a matched book missing from the books WHEN finding THEN returns null`() {
        // Given
        prepareScenario(bookIds = BookId.entries - BookId.GEN)

        // When
        val result = find("gn 3")

        // Then
        assertNull(result)
    }

    private fun find(query: String): ScriptureReferenceSearch? = useCase(
        query = query,
        books = books,
        bookNames = portugueseBookNames,
    )

    private fun assertPassages(
        vararg expected: ScripturePassage,
        result: ScriptureReferenceSearch?,
    ) {
        assertEquals(
            expected = ScriptureReferenceSearch.Passages(
                expected.toList(),
            ),
            actual = result,
        )
    }

    private fun passage(
        bookId: BookId,
        chapterNumber: Int,
        startVerse: Int? = null,
        endVerse: Int? = null,
        isChapterRead: Boolean = false,
    ): ScripturePassage = ScripturePassage(
        bookId = bookId,
        chapterNumber = chapterNumber,
        startVerse = startVerse,
        endVerse = endVerse,
        isChapterRead = isChapterRead,
    )

    private fun prepareScenario(
        verseCounts: Map<Pair<BookId, Int>, Int> = emptyMap(),
        readChapters: Set<Pair<BookId, Int>> = emptySet(),
        bookIds: List<BookId> = BookId.entries,
    ) {
        books = bookIds.map { bookId ->
            BookDataModel(
                id = bookId,
                chapters = (1..chapterCounts.getValue(bookId)).map { number ->
                    val chapter = bookId to number
                    BookChapterModel(
                        number = number,
                        verses = (1..(verseCounts[chapter] ?: DEFAULT_VERSE_COUNT)).map { verse ->
                            VerseModel(
                                number = verse,
                                isRead = false,
                            )
                        },
                        isRead = chapter in readChapters,
                        readUpdatedAt = null,
                    )
                },
                isRead = false,
                isFavorite = false,
            )
        }
    }

    private companion object {
        const val DEFAULT_VERSE_COUNT = 40
    }
}
