package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.episodes.testing.book
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeReferenceRouteFinderTest {
    private val books: List<BookDataModel> = listOf(
        book(
            bookId = BookId.GEN,
            chapterCount = 50,
        ),
        book(
            bookId = BookId.EXO,
            chapterCount = 40,
        ),
    )
    private val portugueseBookNames: Map<BookId, String> = mapOf(
        BookId.GEN to "Gênesis",
        BookId.EXO to "Êxodo",
    )
    private lateinit var finder: EpisodeReferenceRouteFinder
    private lateinit var searchedQueries: MutableList<Triple<String, List<BookDataModel>, Map<BookId, String>>>

    @Test
    fun `GIVEN a verse reference in the app language WHEN finding its route THEN opens that verse of the chapter`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val route = finder.findRouteOrNull(
                reference = "Gênesis 1:1",
                bookNames = portugueseBookNames,
            )

            // Then
            assertEquals(
                ReadNavRoute(
                    bookId = BookId.GEN.name,
                    chapterNumber = 1,
                    isChapterRead = false,
                    isFromBookDetails = false,
                    targetVerseNumbers = listOf(1),
                ),
                route,
            )
        }

    @Test
    fun `GIVEN a verse range reference WHEN finding its route THEN targets every verse of the range`() = runTest {
        // Given
        prepareScenario()

        // When
        val route = finder.findRouteOrNull(
            reference = "Genesis 1:1-3",
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(listOf(1, 2, 3), route?.targetVerseNumbers)
    }

    @Test
    fun `GIVEN an abbreviated chapter reference WHEN finding its route THEN opens the whole chapter`() = runTest {
        // Given
        prepareScenario()

        // When
        val route = finder.findRouteOrNull(
            reference = "Gn 3",
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(
            ReadNavRoute(
                bookId = BookId.GEN.name,
                chapterNumber = 3,
                isChapterRead = false,
                isFromBookDetails = false,
                targetVerseNumbers = emptyList(),
            ),
            route,
        )
    }

    @Test
    fun `GIVEN a passage with a verse range WHEN finding its route THEN carries its book chapter and verses`() =
        runTest {
            // Given
            prepareScenario(
                result = ScriptureReferenceSearch.Passages(
                    listOf(
                        ScripturePassage(
                            bookId = BookId.EXO,
                            chapterNumber = 20,
                            startVerse = 3,
                            endVerse = 5,
                            isChapterRead = true,
                        ),
                    ),
                ),
            )

            // When
            val route = finder.findRouteOrNull(
                reference = "Ex 20:3-5",
                bookNames = portugueseBookNames,
            )

            // Then
            assertEquals(
                ReadNavRoute(
                    bookId = BookId.EXO.name,
                    chapterNumber = 20,
                    isChapterRead = true,
                    isFromBookDetails = false,
                    targetVerseNumbers = listOf(3, 4, 5),
                ),
                route,
            )
        }

    @Test
    fun `GIVEN several passages WHEN finding the route THEN opens the first one`() = runTest {
        // Given
        prepareScenario(
            result = ScriptureReferenceSearch.Passages(
                listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumber = 2,
                    ),
                    passage(
                        bookId = BookId.EXO,
                        chapterNumber = 2,
                    ),
                ),
            ),
        )

        // When
        val route = finder.findRouteOrNull(
            reference = "2",
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(BookId.GEN.name, route?.bookId)
    }

    @Test
    fun `GIVEN a book name another one starts with WHEN finding its route THEN opens the book named exactly`() =
        runTest {
            // Given
            prepareScenario(
                result = ScriptureReferenceSearch.Passages(
                    listOf(
                        passage(
                            bookId = BookId.JOS,
                            chapterNumber = 1,
                        ),
                        passage(
                            bookId = BookId.JOB,
                            chapterNumber = 1,
                        ),
                    ),
                ),
            )

            // When
            val route = finder.findRouteOrNull(
                reference = "Jó 1:1",
                bookNames = mapOf(
                    BookId.JOS to "Josué",
                    BookId.JOB to "Jó",
                ),
            )

            // Then
            assertEquals(BookId.JOB.name, route?.bookId)
        }

    @Test
    fun `GIVEN a reference WHEN finding its route THEN searches it with the books and the given book names`() =
        runTest {
            // Given
            prepareScenario(
                result = ScriptureReferenceSearch.Passages(
                    listOf(
                        passage(
                            bookId = BookId.GEN,
                            chapterNumber = 1,
                        ),
                    ),
                ),
            )

            // When
            finder.findRouteOrNull(
                reference = "Gênesis 1",
                bookNames = portugueseBookNames,
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = "Gênesis 1",
                        second = books,
                        third = portugueseBookNames,
                    ),
                ),
                searchedQueries,
            )
        }

    @Test
    fun `GIVEN text that is not a reference WHEN finding its route THEN returns null`() = runTest {
        // Given
        prepareScenario(result = null)

        // When
        val route = finder.findRouteOrNull(
            reference = "the creation",
            bookNames = portugueseBookNames,
        )

        // Then
        assertNull(route)
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN finding its route THEN returns null`() = runTest {
        // Given
        prepareScenario(
            result = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.GEN,
                chapterNumber = 60,
                chapterCount = 50,
            ),
        )

        // When
        val route = finder.findRouteOrNull(
            reference = "Gênesis 60",
            bookNames = portugueseBookNames,
        )

        // Then
        assertNull(route)
    }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN finding its route THEN returns null`() = runTest {
        // Given
        prepareScenario(
            result = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.GEN,
                chapterNumber = 1,
                verseNumber = 99,
                verseCount = 31,
            ),
        )

        // When
        val route = finder.findRouteOrNull(
            reference = "Gênesis 1:99",
            bookNames = portugueseBookNames,
        )

        // Then
        assertNull(route)
    }

    @Test
    fun `GIVEN no passages WHEN finding the route THEN returns null`() = runTest {
        // Given
        prepareScenario(result = ScriptureReferenceSearch.Passages(emptyList()))

        // When
        val route = finder.findRouteOrNull(
            reference = "Gênesis 1",
            bookNames = portugueseBookNames,
        )

        // Then
        assertNull(route)
    }

    private fun passage(
        bookId: BookId,
        chapterNumber: Int,
    ): ScripturePassage = ScripturePassage(
        bookId = bookId,
        chapterNumber = chapterNumber,
        startVerse = null,
        endVerse = null,
        isChapterRead = false,
    )

    private fun prepareScenario(result: ScriptureReferenceSearch?) {
        searchedQueries = mutableListOf()
        prepareScenario(
            findScripturePassages = { query, searchedBooks, bookNames ->
                searchedQueries += Triple(
                    first = query,
                    second = searchedBooks,
                    third = bookNames,
                )
                result
            },
        )
    }

    private fun prepareScenario(findScripturePassages: FindScripturePassages = FindScripturePassagesUseCase()) {
        finder = EpisodeReferenceRouteFinder(
            findScripturePassages = findScripturePassages,
            booksRepository = FakeBooksRepository(books),
        )
    }
}
