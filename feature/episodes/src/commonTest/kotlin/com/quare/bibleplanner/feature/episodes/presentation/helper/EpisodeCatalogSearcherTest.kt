package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.book
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchEpisodeUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchResultModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeCatalogSearcherTest {
    private val searcher = EpisodeCatalogSearcher(
        bookSearch = BookSearch(
            nameSearch = BookNameSearch(MatchNamesUseCase()),
            findScripturePassages = FindScripturePassagesUseCase(),
        ),
        rowMapper = EpisodeRowMapper(EpisodeLanguagePicker()),
    )
    private val englishNames = mapOf(
        BookId.GEN to "Genesis",
        BookId.EXO to "Exodus",
        BookId.JOB to "Job",
        BookId.JOL to "Joel",
        BookId.JHN to "John",
    )
    private val portugueseNames = mapOf(
        BookId.GEN to "Gênesis",
        BookId.EXO to "Êxodo",
        BookId.JOB to "Jó",
        BookId.JOL to "Joel",
        BookId.JHN to "João",
        BookId.LUK to "Lucas",
        BookId.JUD to "Judas",
    )
    private val english = EpisodeLocaleModel(
        language = Language.ENGLISH,
        bookNames = englishNames,
    )
    private val portuguese = EpisodeLocaleModel(
        language = Language.PORTUGUESE_BRAZIL,
        bookNames = portugueseNames,
    )
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(
            episode(
                number = 0,
                chapters = null,
            ),
            episode(
                number = 1,
                chapters = 1..2,
            ),
            episode(
                number = 2,
                chapters = 3..5,
            ),
            episode(
                number = 3,
                chapters = 5..7,
            ),
        ),
        progress = listOf(
            progress(
                episode = 2,
                positionSeconds = 300.0,
            ),
        ),
    )
    private val exodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(
            episode(
                number = 1,
                chapters = 1..3,
            ),
        ),
    )
    private val bibleBooks = listOf(
        book(
            bookId = BookId.GEN,
            chapterCount = 50,
        ),
        book(
            bookId = BookId.EXO,
            chapterCount = 40,
        ),
        book(
            bookId = BookId.JHN,
            chapterCount = 21,
        ),
    )

    @Test
    fun `GIVEN a blank query WHEN searching THEN lists every book and nothing else`() {
        // Given
        val books = listOf(
            bookRow(BookId.GEN),
            bookRow(BookId.EXO),
        )

        // When
        val result = search(
            query = "   ",
            books = books,
        )

        // Then
        assertEquals(
            EpisodeSearchResultModel(
                books = books,
                episodes = emptyList(),
                notice = null,
                correction = null,
                isReference = false,
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a free user WHEN searching a chapter THEN shows the locked episode covering it above its series`() {
        // Given
        val query = "genesis 3"

        // When
        val result = search(query = query)

        // Then
        assertEquals(
            EpisodeSearchResultModel(
                books = listOf(bookRow(BookId.GEN)),
                episodes = listOf(
                    EpisodeSearchEpisodeUiModel(
                        bookId = BookId.GEN,
                        bookName = "Genesis",
                        row = EpisodeRowUiModel(
                            number = 2,
                            title = "Episode 2",
                            thumbnailUrl = null,
                            firstChapter = 3,
                            lastChapter = 5,
                            durationMinutes = 10,
                            progressPercent = 50,
                            isFinished = false,
                            isLocked = true,
                            playback = EpisodeRowPlayback.NONE,
                            download = EpisodeRowDownload.Hidden,
                        ),
                    ),
                ),
                notice = null,
                correction = null,
                isReference = true,
            ),
            result,
        )
    }

    @Test
    fun `GIVEN an episode covering a range of chapters WHEN searching a chapter inside it THEN shows that episode`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(
                    number = 3,
                    chapters = 6..9,
                ),
            ),
        )

        // When
        val result = search(
            query = "genesis 7",
            series = listOf(series),
        )

        // Then
        assertEquals(listOf(BookId.GEN to 3), result.episodes.map { it.bookId to it.row.number })
    }

    @Test
    fun `GIVEN a name the filters hide WHEN searching it THEN finds nothing instead of correcting to a shown name`() {
        // Given
        val books = listOf(
            bookRow(BookId.JOB),
            bookRow(BookId.JOL),
        )

        // When
        val result = searcher.search(
            query = "joel",
            books = books,
            isAllowed = { book -> book.bookId != BookId.JOL },
            sortOrder = null,
            series = emptyList(),
            bibleBooks = emptyList(),
            locale = english,
            isPro = false,
            session = null,
        )

        // Then
        assertEquals(emptyList(), result.books)
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN the episode a chapter points at playing WHEN searching the chapter THEN its row shows it playing`() {
        // Given
        val playing = session(
            bookId = BookId.GEN,
            episode = 2,
            status = EpisodePlaybackStatusModel.PLAYING,
        )

        // When
        val result = search(
            query = "genesis 3",
            session = playing,
        )

        // Then
        assertEquals(listOf(EpisodeRowPlayback.PLAYING), result.episodes.map { episode -> episode.row.playback })
    }

    @Test
    fun `GIVEN a Pro user WHEN searching a chapter THEN shows the episode covering it unlocked`() {
        // Given
        val isPro = true

        // When
        val result = search(
            query = "genesis 3",
            isPro = isPro,
        )

        // Then
        assertFalse(
            result.episodes
                .single()
                .row.isLocked,
        )
    }

    @Test
    fun `GIVEN an abbreviation WHEN searching a chapter THEN shows the episode covering it`() {
        // Given
        val query = "gn 3"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(BookId.GEN to 2), result.episodes.map { it.bookId to it.row.number })
        assertTrue(result.isReference)
    }

    @Test
    fun `GIVEN Portuguese names WHEN searching a verse THEN shows the episode covering its chapter in Portuguese`() {
        // Given
        val books = listOf(
            bookRow(
                bookId = BookId.GEN,
                names = portugueseNames,
            ),
        )

        // When
        val result = search(
            query = "Gênesis 3:16",
            books = books,
            locale = portuguese,
        )

        // Then
        val episode = result.episodes.single()
        assertEquals("Gênesis", episode.bookName)
        assertEquals(2, episode.row.number)
        assertEquals("Episodio 2", episode.row.title)
        assertEquals(books, result.books)
        assertNull(result.notice)
    }

    @Test
    fun `GIVEN a chapter two episodes cover WHEN searching it THEN shows both episodes`() {
        // Given
        val query = "genesis 5"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(2, 3), result.episodes.map { it.row.number })
    }

    @Test
    fun `GIVEN a series with an introduction WHEN searching its first chapter THEN leaves the introduction out`() {
        // Given
        val query = "genesis 1"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(1), result.episodes.map { it.row.number })
    }

    @Test
    fun `GIVEN a chapter no episode covers yet WHEN searching it THEN keeps the series without episodes`() {
        // Given
        val query = "genesis 30"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(bookRow(BookId.GEN)), result.books)
        assertTrue(result.episodes.isEmpty())
        assertNull(result.notice)
        assertTrue(result.isReference)
    }

    @Test
    fun `GIVEN a coming soon book WHEN searching one of its chapters THEN keeps its row without episodes`() {
        // Given
        val comingSoonJohn = bookRow(
            bookId = BookId.JHN,
            isComingSoon = true,
        )

        // When
        val result = search(
            query = "john 3",
            books = listOf(bookRow(BookId.GEN), comingSoonJohn),
        )

        // Then
        assertEquals(listOf(comingSoonJohn), result.books)
        assertTrue(result.episodes.isEmpty())
        assertTrue(result.isReference)
    }

    @Test
    fun `GIVEN a chapter of a book the filters hide WHEN searching it THEN tells nothing about that book`() {
        // Given
        val query = "genesis 60"

        // When
        val result = searcher.search(
            query = query,
            books = listOf(bookRow(BookId.GEN), bookRow(BookId.EXO)),
            isAllowed = { book -> book.bookId != BookId.GEN },
            sortOrder = null,
            series = listOf(genesis, exodus),
            bibleBooks = bibleBooks,
            locale = english,
            isPro = false,
            session = null,
        )

        // Then
        assertEquals(emptyList(), result.books)
        assertNull(result.notice)
    }

    @Test
    fun `GIVEN an order on WHEN searching THEN lists the shown series in that order`() {
        // Given
        val sortOrder = NameSortOrder.AlphabeticalDescending

        // When
        val result = searcher.search(
            query = "jo",
            books = listOf(bookRow(BookId.JOB), bookRow(BookId.JOL), bookRow(BookId.JHN)),
            isAllowed = { book -> book.bookId != BookId.JHN },
            sortOrder = sortOrder,
            series = emptyList(),
            bibleBooks = emptyList(),
            locale = english,
            isPro = false,
            session = null,
        )

        // Then
        assertEquals(listOf(BookId.JOL, BookId.JOB), result.books.map(EpisodeBookUiModel::bookId))
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN searching it THEN tells so and keeps the book`() {
        // Given
        val query = "genesis 60"

        // When
        val result = search(query = query)

        // Then
        assertEquals(
            EpisodeSearchResultModel(
                books = listOf(bookRow(BookId.GEN)),
                episodes = emptyList(),
                notice = BookReferenceNoticeModel.ChapterNotFound(
                    bookName = "Genesis",
                    chapterNumber = 60,
                    chapterCount = 50,
                ),
                correction = null,
                isReference = true,
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN searching it THEN tells so and keeps the book`() {
        // Given
        val query = "genesis 3:99"

        // When
        val result = search(query = query)

        // Then
        assertEquals(
            BookReferenceNoticeModel.VerseNotFound(
                bookName = "Genesis",
                chapterNumber = 3,
                verseNumber = 99,
                verseCount = 31,
            ),
            result.notice,
        )
        assertEquals(listOf(bookRow(BookId.GEN)), result.books)
        assertTrue(result.episodes.isEmpty())
    }

    @Test
    fun `GIVEN a book the tab does not list WHEN searching one of its chapters THEN is not a reference`() {
        // Given
        val books = listOf(bookRow(BookId.GEN))

        // When
        val result = search(
            query = "exodus 3",
            books = books,
        )

        // Then
        assertFalse(result.isReference)
        assertTrue(result.episodes.isEmpty())
        assertNull(result.notice)
        assertTrue(result.books.isEmpty())
    }

    @Test
    fun `GIVEN no Bible chapters loaded WHEN searching a chapter THEN falls back to the name search`() {
        // Given
        val noBibleBooks = emptyList<BookDataModel>()

        // When
        val result = search(
            query = "genesis 3",
            bibleBooks = noBibleBooks,
        )

        // Then
        assertFalse(result.isReference)
        assertTrue(result.episodes.isEmpty())
        assertNull(result.notice)
    }

    @Test
    fun `GIVEN no Bible chapters loaded WHEN searching a name THEN finds its series`() {
        // Given
        val noBibleBooks = emptyList<BookDataModel>()

        // When
        val result = search(
            query = "genesis",
            bibleBooks = noBibleBooks,
        )

        // Then
        assertEquals(listOf(bookRow(BookId.GEN)), result.books)
        assertFalse(result.isReference)
    }

    @Test
    fun `GIVEN a misspelled name WHEN searching THEN shows the closest series and the correction`() {
        // Given
        val query = "genesys"

        // When
        val result = search(query = query)

        // Then
        assertEquals(
            EpisodeSearchResultModel(
                books = listOf(bookRow(BookId.GEN)),
                episodes = emptyList(),
                notice = null,
                correction = SearchCorrectionModel<BookId>(
                    shownName = "Genesis",
                    typedQuery = "genesys",
                    suggestions = emptyList(),
                ),
                isReference = false,
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled name with a chapter WHEN searching THEN shows its episode and the correction`() {
        // Given
        val query = "gnesis 3"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(bookRow(BookId.GEN)), result.books)
        assertEquals(listOf(2), result.episodes.map { episode -> episode.row.number })
        assertEquals("Genesis 3", result.correction?.shownName)
        assertTrue(result.isReference)
    }

    @Test
    fun `GIVEN an unlisted book spelled like a listed one WHEN searching its chapter THEN does not correct it`() {
        // Given
        val books = portugueseRows(BookId.LUK)

        // When
        val result = search(
            query = "Judas 1",
            books = books,
            bibleBooks = listOf(
                book(
                    bookId = BookId.LUK,
                    chapterCount = 24,
                ),
                book(
                    bookId = BookId.JUD,
                    chapterCount = 1,
                ),
            ),
            locale = portuguese,
        )

        // Then
        assertTrue(result.books.isEmpty())
        assertNull(result.correction)
        assertFalse(result.isReference)
    }

    @Test
    fun `GIVEN a misspelling as close to two names WHEN searching THEN suggests the one not shown`() {
        // Given
        val books = listOf(
            bookRow(BookId.JOB),
            bookRow(BookId.JOL),
        )

        // When
        val result = search(
            query = "Jol",
            books = books,
        )

        // Then
        val correction = result.correction
        val shownName = result.books.single().name
        assertEquals(shownName, correction?.shownName)
        assertEquals("Jol", correction?.typedQuery)
        assertEquals(
            setOf("Job", "Joel"),
            setOf(shownName) + correction?.suggestions.orEmpty().map { it.name },
        )
    }

    @Test
    fun `GIVEN a name found as typed WHEN searching THEN shows no correction`() {
        // Given
        val query = "exod"

        // When
        val result = search(query = query)

        // Then
        assertEquals(listOf(bookRow(BookId.EXO)), result.books)
        assertNull(result.correction)
    }

    @Test
    fun `GIVEN a tapped suggestion pinned WHEN searching its name THEN shows only that book`() {
        // Given
        val books = portugueseRows(BookId.JOB, BookId.JHN)
        searcher.pin(BookId.JOB)

        // When
        val result = search(
            query = "Jó",
            books = books,
            locale = portuguese,
        )

        // Then
        assertEquals(listOf(BookId.JOB), result.books.map(EpisodeBookUiModel::bookId))
    }

    @Test
    fun `GIVEN nothing pinned WHEN searching a short name THEN shows every book containing it`() {
        // Given
        val books = portugueseRows(BookId.JOB, BookId.JHN)

        // When
        val result = search(
            query = "Jó",
            books = books,
            locale = portuguese,
        )

        // Then
        assertEquals(listOf(BookId.JOB, BookId.JHN), result.books.map(EpisodeBookUiModel::bookId))
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching another text THEN no longer pins it`() {
        // Given
        val books = portugueseRows(BookId.JOB, BookId.JHN)
        searcher.pin(BookId.JOB)

        // When
        val result = search(
            query = "Jo",
            books = books,
            locale = portuguese,
        )

        // Then
        assertEquals(listOf(BookId.JOB, BookId.JHN), result.books.map(EpisodeBookUiModel::bookId))
    }

    @Test
    fun `GIVEN a suggestion pinned then unpinned WHEN searching its name THEN shows every book containing it`() {
        // Given
        val books = portugueseRows(BookId.JOB, BookId.JHN)
        searcher.pin(BookId.JOB)
        searcher.unpin()

        // When
        val result = search(
            query = "Jó",
            books = books,
            locale = portuguese,
        )

        // Then
        assertEquals(listOf(BookId.JOB, BookId.JHN), result.books.map(EpisodeBookUiModel::bookId))
    }

    private fun portugueseRows(vararg bookIds: BookId): List<EpisodeBookUiModel> = bookIds.map { bookId ->
        bookRow(
            bookId = bookId,
            names = portugueseNames,
        )
    }

    private fun bookRow(
        bookId: BookId,
        names: Map<BookId, String> = englishNames,
        isComingSoon: Boolean = false,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = names.getValue(bookId),
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = isComingSoon,
        unstartedAccess = null,
    )

    private fun search(
        query: String,
        books: List<EpisodeBookUiModel> = listOf(bookRow(BookId.GEN), bookRow(BookId.EXO)),
        series: List<EpisodeSeriesProgressModel> = listOf(genesis, exodus),
        bibleBooks: List<BookDataModel> = this.bibleBooks,
        locale: EpisodeLocaleModel = english,
        isPro: Boolean = false,
        session: EpisodePlaybackSessionModel? = null,
    ): EpisodeSearchResultModel = searcher.search(
        query = query,
        books = books,
        isAllowed = { true },
        sortOrder = null,
        series = series,
        bibleBooks = bibleBooks,
        locale = locale,
        isPro = isPro,
        session = session,
    )
}
