package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceResultModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class BookReferenceSearcherTest {
    private lateinit var searcher: BookReferenceSearcher
    private lateinit var verseTextReads: List<ChapterRef>
    private lateinit var searchedQueries: List<String>

    private val genesis = BookDataModel(
        id = BookId.GEN,
        chapters = listOf(
            chapter(number = 1),
            chapter(number = 2),
            chapter(number = 3),
        ),
        isRead = false,
        isFavorite = false,
    )
    private val john = BookDataModel(
        id = BookId.JHN,
        chapters = listOf(chapter(number = 1)),
        isRead = false,
        isFavorite = false,
    )
    private val books = listOf(genesis, john)
    private val bookNames = mapOf(
        BookId.GEN to "Gênesis",
        BookId.JHN to "João",
    )
    private val genesisOneInAra = ChapterRef(
        bibleVersionId = ARA,
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisOneInNvi = ChapterRef(
        bibleVersionId = NVI,
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisOneTexts = mapOf(
        1 to "No princípio",
        2 to "A terra era sem forma",
        3 to "Haja luz",
        4 to "Viu Deus que a luz era boa",
    )

    @Test
    fun `GIVEN a text that is not a reference WHEN searching THEN returns no result`() {
        // Given
        prepareScenario(searchResult = null)

        // When
        val result = search()

        // Then
        assertNull(result)
        assertEquals(listOf(QUERY), searchedQueries)
    }

    @Test
    fun `GIVEN a whole chapter WHEN searching THEN titles it with the book name and chapter without verse text`() {
        // Given
        prepareScenario(
            searchResult = passages(
                passage(
                    chapterNumber = 2,
                    isChapterRead = true,
                ),
            ),
        )

        // When
        val result = search()

        // Then
        assertEquals(
            BookReferenceResultModel(
                passages = listOf(
                    BookPassageModel(
                        bookId = BookId.GEN,
                        title = "Gênesis 2",
                        chapterNumber = 2,
                        chapterCount = 3,
                        startVerse = null,
                        endVerse = null,
                        isChapterRead = true,
                        verseText = null,
                    ),
                ),
                notice = null,
                bookIds = setOf(BookId.GEN),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a single verse not read yet WHEN searching THEN titles it with the verse and shows it loading`() {
        // Given
        prepareScenario(searchResult = passages(passage(startVerse = 13)))

        // When
        val passage = search()?.passages?.single()

        // Then
        assertEquals("Gênesis 1:13", passage?.title)
        assertEquals(13, passage?.startVerse)
        assertNull(passage?.endVerse)
        assertEquals(BookPassageVerseText.Loading, passage?.verseText)
    }

    @Test
    fun `GIVEN a verse range WHEN searching THEN titles it with an en dash between the verses`() {
        // Given
        prepareScenario(
            searchResult = passages(
                passage(
                    startVerse = 4,
                    endVerse = 7,
                ),
            ),
        )

        // When
        val passage = search()?.passages?.single()

        // Then
        assertEquals("Gênesis 1:4–7", passage?.title)
        assertEquals(4, passage?.startVerse)
        assertEquals(7, passage?.endVerse)
    }

    @Test
    fun `GIVEN passages of two books WHEN searching THEN keeps their order and names both books`() {
        // Given
        prepareScenario(
            searchResult = passages(
                passage(),
                passage(bookId = BookId.JHN),
            ),
        )

        // When
        val result = search()

        // Then
        assertEquals(
            listOf("Gênesis 1", "João 1"),
            result?.passages?.map { it.title },
        )
        assertEquals(listOf(3, 1), result?.passages?.map { it.chapterCount })
        assertEquals(setOf(BookId.GEN, BookId.JHN), result?.bookIds)
    }

    @Test
    fun `GIVEN a book without a loaded name WHEN searching THEN titles it with its id`() {
        // Given
        prepareScenario(searchResult = passages(passage(bookId = BookId.EXO)))

        // When
        val passage = search()?.passages?.single()

        // Then
        assertEquals("EXO 1", passage?.title)
        assertEquals(0, passage?.chapterCount)
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN searching THEN returns only a chapter notice for that book`() {
        // Given
        prepareScenario(
            searchResult = ScriptureReferenceSearch.ChapterNotFound(
                bookId = BookId.GEN,
                chapterNumber = 51,
                chapterCount = 50,
            ),
        )

        // When
        val result = search()

        // Then
        assertEquals(
            BookReferenceResultModel(
                passages = emptyList(),
                notice = BookReferenceNoticeModel.ChapterNotFound(
                    bookName = "Gênesis",
                    chapterNumber = 51,
                    chapterCount = 50,
                ),
                bookIds = setOf(BookId.GEN),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN searching THEN returns only a verse notice for that book`() {
        // Given
        prepareScenario(
            searchResult = ScriptureReferenceSearch.VerseNotFound(
                bookId = BookId.JHN,
                chapterNumber = 3,
                verseNumber = 40,
                verseCount = 36,
            ),
        )

        // When
        val result = search()

        // Then
        assertEquals(
            BookReferenceResultModel(
                passages = emptyList(),
                notice = BookReferenceNoticeModel.VerseNotFound(
                    bookName = "João",
                    chapterNumber = 3,
                    verseNumber = 40,
                    verseCount = 36,
                ),
                bookIds = setOf(BookId.JHN),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN verses and a whole chapter WHEN finding the chapters to load THEN asks only for the verse chapters`() {
        // Given
        prepareScenario(
            searchResult = passages(
                passage(startVerse = 1),
                passage(
                    startVerse = 3,
                    endVerse = 4,
                ),
                passage(bookId = BookId.JHN),
            ),
        )
        val result = search()

        // When
        val chapters = searcher.findChaptersToLoad(result)

        // Then
        assertEquals(
            setOf(
                ChapterLocationModel(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
            ),
            chapters,
        )
    }

    @Test
    fun `GIVEN a chapter already asked for WHEN finding the chapters to load again THEN asks for nothing`() {
        // Given
        prepareScenario(searchResult = passages(passage(startVerse = 1)))
        searcher.findChaptersToLoad(search())

        // When
        val chapters = searcher.findChaptersToLoad(search())

        // Then
        assertTrue(chapters.isEmpty())
    }

    @Test
    fun `GIVEN no result WHEN finding the chapters to load THEN asks for nothing`() {
        // Given
        prepareScenario(searchResult = null)

        // When
        val chapters = searcher.findChaptersToLoad(null)

        // Then
        assertTrue(chapters.isEmpty())
    }

    @Test
    fun `GIVEN no version known yet WHEN finding the chapters to load THEN asks for nothing`() {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 1)),
            versionId = null,
        )

        // When
        val chapters = searcher.findChaptersToLoad(search())

        // Then
        assertTrue(chapters.isEmpty())
    }

    @Test
    fun `GIVEN a verse range WHEN its chapter loads THEN shows the verses joined by a space`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(
                passage(
                    startVerse = 2,
                    endVerse = 4,
                ),
            ),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
        )
        val chapters = searcher.findChaptersToLoad(search())

        // When
        searcher.loadVerseTexts(chapters)

        // Then
        assertEquals(
            BookPassageVerseText.Loaded("A terra era sem forma Haja luz Viu Deus que a luz era boa"),
            search()?.passages?.single()?.verseText,
        )
        assertEquals(listOf(genesisOneInAra), verseTextReads)
    }

    @Test
    fun `GIVEN a version without the chapter texts WHEN its chapter loads THEN shows the verse as unavailable`() =
        runTest {
            // Given
            prepareScenario(searchResult = passages(passage(startVerse = 3)))
            val chapters = searcher.findChaptersToLoad(search())

            // When
            searcher.loadVerseTexts(chapters)

            // Then
            assertEquals(BookPassageVerseText.Unavailable, search()?.passages?.single()?.verseText)
        }

    @Test
    fun `GIVEN reading the chapter texts fails WHEN its chapter loads THEN shows no verse text`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 3)),
            readFailure = IllegalStateException("database closed"),
        )
        val chapters = searcher.findChaptersToLoad(search())

        // When
        searcher.loadVerseTexts(chapters)

        // Then
        assertEquals(BookPassageVerseText.Hidden, search()?.passages?.single()?.verseText)
    }

    @Test
    fun `GIVEN a chapter without text WHEN the version finishes downloading THEN reads it again and shows the text`() =
        runTest {
            // Given
            val verseTexts = mutableMapOf<ChapterRef, Map<Int, String>>()
            prepareScenario(
                searchResult = passages(passage(startVerse = 3)),
                verseTexts = verseTexts,
            )
            searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))
            verseTexts[genesisOneInAra] = genesisOneTexts

            // When
            searcher.setTextSource(
                textSource(
                    id = ARA,
                    isDownloaded = false,
                ),
            )
            searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))

            // Then
            assertEquals(
                BookPassageVerseText.Loaded(genesisOneTexts.getValue(3)),
                search()?.passages?.single()?.verseText,
            )
            assertEquals(listOf(genesisOneInAra, genesisOneInAra), verseTextReads)
        }

    @Test
    fun `GIVEN a failed chapter WHEN the version download state changes THEN asks for it again`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 3)),
            readFailure = IllegalStateException("database closed"),
        )
        searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))

        // When
        searcher.setTextSource(
            textSource(
                id = ARA,
                isDownloaded = false,
            ),
        )

        // Then
        assertEquals(1, searcher.findChaptersToLoad(search()).size)
    }

    @Test
    fun `GIVEN loaded texts WHEN the version is deleted THEN forgets them and asks for the chapter again`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 3)),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
        )
        searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))

        // When
        searcher.setTextSource(
            textSource(
                id = ARA,
                isDownloaded = false,
            ),
        )

        // Then
        assertEquals(BookPassageVerseText.Loading, search()?.passages?.single()?.verseText)
        assertEquals(1, searcher.findChaptersToLoad(search()).size)
    }

    @Test
    fun `GIVEN a downloaded chapter without the verse WHEN its chapter loads THEN shows no verse text`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 9)),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
        )
        val chapters = searcher.findChaptersToLoad(search())

        // When
        searcher.loadVerseTexts(chapters)

        // Then
        assertEquals(BookPassageVerseText.Hidden, search()?.passages?.single()?.verseText)
    }

    @Test
    fun `GIVEN loaded texts WHEN the same version is set again THEN keeps them without reading again`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 1)),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
        )
        searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))

        // When
        searcher.setTextSource(textSource(ARA))

        // Then
        assertEquals(BookPassageVerseText.Loaded("No princípio"), search()?.passages?.single()?.verseText)
        assertTrue(searcher.findChaptersToLoad(search()).isEmpty())
    }

    @Test
    fun `GIVEN loaded texts WHEN another version is set THEN forgets them and asks for the chapter again`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 1)),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
        )
        searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))

        // When
        searcher.setTextSource(textSource(NVI))

        // Then
        assertEquals(BookPassageVerseText.Loading, search()?.passages?.single()?.verseText)
        assertEquals(
            setOf(
                ChapterLocationModel(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
            ),
            searcher.findChaptersToLoad(search()),
        )
    }

    @Test
    fun `GIVEN another version set WHEN the chapter loads again THEN shows the text of the new version`() = runTest {
        // Given
        prepareScenario(
            searchResult = passages(passage(startVerse = 1)),
            verseTexts = mapOf(
                genesisOneInAra to genesisOneTexts,
                genesisOneInNvi to mapOf(1 to "No princípio Deus criou"),
            ),
        )
        searcher.loadVerseTexts(searcher.findChaptersToLoad(search()))
        searcher.setTextSource(textSource(NVI))
        val chapters = searcher.findChaptersToLoad(search())

        // When
        searcher.loadVerseTexts(chapters)

        // Then
        assertEquals(
            BookPassageVerseText.Loaded("No princípio Deus criou"),
            search()?.passages?.single()?.verseText,
        )
        assertEquals(listOf(genesisOneInAra, genesisOneInNvi), verseTextReads)
    }

    @Test
    fun `GIVEN texts still loading WHEN the version changes before they finish THEN drops them`() = runTest {
        // Given
        val araGate = CompletableDeferred<Unit>()
        prepareScenario(
            searchResult = passages(passage(startVerse = 1)),
            verseTexts = mapOf(genesisOneInAra to genesisOneTexts),
            gates = mapOf(ARA to araGate),
        )
        val chapters = searcher.findChaptersToLoad(search())
        backgroundScope.launch { searcher.loadVerseTexts(chapters) }
        runCurrent()

        // When
        searcher.setTextSource(textSource(NVI))
        araGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(BookPassageVerseText.Loading, search()?.passages?.single()?.verseText)
    }

    @Test
    fun `GIVEN a read still running WHEN the version finishes downloading before it ends THEN asks for it again`() =
        runTest {
            // Given
            val araGate = CompletableDeferred<Unit>()
            prepareScenario(
                searchResult = passages(passage(startVerse = 3)),
                gates = mapOf(ARA to araGate),
            )
            val chapters = searcher.findChaptersToLoad(search())
            backgroundScope.launch { searcher.loadVerseTexts(chapters) }
            runCurrent()

            // When
            searcher.setTextSource(
                textSource(
                    id = ARA,
                    isDownloaded = false,
                ),
            )
            araGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(chapters, searcher.findChaptersToLoad(search()))
        }

    private fun textSource(
        id: String,
        isDownloaded: Boolean = true,
    ): SelectedBibleTextSourceModel = SelectedBibleTextSourceModel(
        versionId = id,
        isDownloaded = isDownloaded,
    )

    private fun search(): BookReferenceResultModel? = searcher.search(
        query = QUERY,
        books = books,
        bookNames = bookNames,
    )

    private fun passages(vararg passages: ScripturePassage): ScriptureReferenceSearch =
        ScriptureReferenceSearch.Passages(passages.toList())

    private fun passage(
        bookId: BookId = BookId.GEN,
        chapterNumber: Int = 1,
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

    private fun chapter(number: Int): BookChapterModel = BookChapterModel(
        number = number,
        verses = emptyList(),
        isRead = false,
        readUpdatedAt = null,
    )

    private fun prepareScenario(
        searchResult: ScriptureReferenceSearch?,
        versionId: String? = ARA,
        verseTexts: Map<ChapterRef, Map<Int, String>> = emptyMap(),
        gates: Map<String, CompletableDeferred<Unit>> = emptyMap(),
        readFailure: Exception? = null,
    ) {
        val reads = mutableListOf<ChapterRef>()
        verseTextReads = reads
        val queries = mutableListOf<String>()
        searchedQueries = queries
        searcher = BookReferenceSearcher(
            findScripturePassages = { query, _, _ ->
                queries += query
                searchResult
            },
            getChapterVerseTexts = { chapter ->
                reads += chapter
                gates[chapter.bibleVersionId]?.await()
                readFailure?.let { throw it }
                verseTexts[chapter].orEmpty()
            },
        )
        versionId?.let { id -> searcher.setTextSource(textSource(id)) }
    }

    private companion object {
        const val QUERY = "gn 1"
        const val ARA = "ARA"
        const val NVI = "NVI"
    }
}
