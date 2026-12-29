package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.series
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeBookUiMapperTest {
    private val mapper = EpisodeBookUiMapper(
        bookGroupMapper = BookGroupMapper(),
        progressSummarizer = SeriesProgressSummarizer(),
        languagePicker = EpisodeLanguagePicker(),
    )
    private val portugueseLocale = EpisodeLocaleModel(
        language = Language.PORTUGUESE_BRAZIL,
        bookNames = mapOf(
            BookId.GEN to "Gênesis",
            BookId.EXO to "Êxodo",
            BookId.MAT to "Mateus",
        ),
    )

    @Test
    fun `GIVEN a published series with a cover WHEN mapping the books THEN shows its name cover and progress`() {
        // Given
        val catalog = createCatalog(
            series = listOf(
                EpisodeSeriesProgressModel(
                    series = series(
                        bookId = BookId.EXO,
                        episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                        coverUrl = COVER_URL,
                    ),
                    progress = listOf(
                        progress(
                            episode = 1,
                            isFinished = true,
                        ),
                    ),
                ),
            ),
            comingSoonBookIds = emptyList(),
        )

        // When
        val books = mapper.toBooks(
            catalog = catalog,
            locale = portugueseLocale,
            isPro = false,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeBookUiModel(
                    bookId = BookId.EXO,
                    name = "Êxodo",
                    coverUrl = COVER_URL,
                    listenedCount = 1,
                    episodeCount = 4,
                    percent = 25,
                    isCompleted = false,
                    isComingSoon = false,
                    unstartedAccess = null,
                ),
            ),
            books,
        )
    }

    @Test
    fun `GIVEN every episode of a series finished WHEN mapping the books THEN shows it completed`() {
        // Given
        val catalog = createCatalog(
            series = listOf(
                EpisodeSeriesProgressModel(
                    series = series(
                        bookId = BookId.GEN,
                        episodes = listOf(episode(0)),
                    ),
                    progress = listOf(
                        progress(
                            episode = 0,
                            isFinished = true,
                        ),
                    ),
                ),
            ),
            comingSoonBookIds = emptyList(),
        )

        // When
        val book = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = false,
            ).single()

        // Then
        assertEquals(
            EpisodeBookUiModel(
                bookId = BookId.GEN,
                name = "Gênesis",
                coverUrl = null,
                listenedCount = 1,
                episodeCount = 1,
                percent = 100,
                isCompleted = true,
                isComingSoon = false,
                unstartedAccess = null,
            ),
            book,
        )
    }

    @Test
    fun `GIVEN a series without a cover WHEN mapping the books THEN uses its first thumbnail in the app language`() {
        // Given
        val catalog = createCatalog(
            series = listOf(
                EpisodeSeriesProgressModel(
                    series = series(
                        bookId = BookId.GEN,
                        episodes = listOf(illustratedEpisode(0)),
                    ),
                    progress = emptyList(),
                ),
            ),
            comingSoonBookIds = emptyList(),
        )

        // When
        val book = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = false,
            ).single()

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 0,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            book.coverUrl,
        )
    }

    @Test
    fun `GIVEN a book with no name in the locale WHEN mapping the books THEN names it by its id`() {
        // Given
        val catalog = createCatalog(
            series = listOf(
                EpisodeSeriesProgressModel(
                    series = series(
                        bookId = BookId.REV,
                        episodes = listOf(episode(0)),
                    ),
                    progress = emptyList(),
                ),
            ),
            comingSoonBookIds = listOf(BookId.JHN),
        )

        // When
        val names = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = false,
            ).map { book -> book.name }

        // Then
        assertEquals(listOf("REV", "JHN"), names)
    }

    @Test
    fun `GIVEN published and coming soon books WHEN mapping the books THEN lists the published ones first`() {
        // Given
        val catalog = createCatalog(
            series = listOf(
                EpisodeSeriesProgressModel(
                    series = series(
                        bookId = BookId.MAT,
                        episodes = listOf(episode(0)),
                    ),
                    progress = emptyList(),
                ),
            ),
            comingSoonBookIds = listOf(BookId.GEN),
        )

        // When
        val books = mapper.toBooks(
            catalog = catalog,
            locale = portugueseLocale,
            isPro = false,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeBookUiModel(
                    bookId = BookId.MAT,
                    name = "Mateus",
                    coverUrl = null,
                    listenedCount = 0,
                    episodeCount = 1,
                    percent = 0,
                    isCompleted = false,
                    isComingSoon = false,
                    unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                ),
                EpisodeBookUiModel(
                    bookId = BookId.GEN,
                    name = "Gênesis",
                    coverUrl = null,
                    listenedCount = 0,
                    episodeCount = 0,
                    percent = 0,
                    isCompleted = false,
                    isComingSoon = true,
                    unstartedAccess = null,
                ),
            ),
            books,
        )
    }

    @Test
    fun `GIVEN a series without an introduction WHEN mapping the books without Pro THEN marks it as Pro`() {
        // Given
        val catalog = createGenesisCatalog(
            episodeNumber = 1,
            progress = emptyList(),
        )

        // When
        val access = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = false,
            ).single()
            .unstartedAccess

        // Then
        assertEquals(EpisodeBookAccess.PRO, access)
    }

    @Test
    fun `GIVEN a series with an introduction WHEN mapping the books for a Pro person THEN marks it as included`() {
        // Given
        val catalog = createGenesisCatalog(
            episodeNumber = 0,
            progress = emptyList(),
        )

        // When
        val access = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = true,
            ).single()
            .unstartedAccess

        // Then
        assertEquals(EpisodeBookAccess.INCLUDED, access)
    }

    @Test
    fun `GIVEN a series without an introduction WHEN mapping the books for a Pro person THEN marks it as included`() {
        // Given
        val catalog = createGenesisCatalog(
            episodeNumber = 1,
            progress = emptyList(),
        )

        // When
        val access = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = true,
            ).single()
            .unstartedAccess

        // Then
        assertEquals(EpisodeBookAccess.INCLUDED, access)
    }

    @Test
    fun `GIVEN a series heard partway WHEN mapping the books without Pro THEN shows no access`() {
        // Given
        val catalog = createGenesisCatalog(
            episodeNumber = 0,
            progress = listOf(
                progress(
                    episode = 0,
                    positionSeconds = 100.0,
                ),
            ),
        )

        // When
        val access = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = false,
            ).single()
            .unstartedAccess

        // Then
        assertNull(access)
    }

    @Test
    fun `GIVEN a series with a finished episode WHEN mapping the books for a Pro person THEN shows no access`() {
        // Given
        val catalog = createGenesisCatalog(
            episodeNumber = 1,
            progress = listOf(
                progress(
                    episode = 1,
                    isFinished = true,
                ),
            ),
        )

        // When
        val access = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = true,
            ).single()
            .unstartedAccess

        // Then
        assertNull(access)
    }

    @Test
    fun `GIVEN a coming soon book WHEN mapping the books for a Pro person THEN shows no access`() {
        // Given
        val catalog = createCatalog(
            series = emptyList(),
            comingSoonBookIds = listOf(BookId.GEN),
        )

        // When
        val book = mapper
            .toBooks(
                catalog = catalog,
                locale = portugueseLocale,
                isPro = true,
            ).single()

        // Then
        assertNull(book.unstartedAccess)
    }

    @Test
    fun `GIVEN books out of the Bible order WHEN grouping THEN orders the groups and their books as the Bible does`() {
        // Given
        val books = listOf(BookId.REV, BookId.JHN, BookId.EXO, BookId.MAT, BookId.GEN).map(::book)

        // When
        val groups = mapper.toGroups(books)

        // Then
        assertEquals(
            listOf(
                EpisodeBookGroupUiModel(
                    group = BookGroup.Pentateuch,
                    books = listOf(book(BookId.GEN), book(BookId.EXO)),
                ),
                EpisodeBookGroupUiModel(
                    group = BookGroup.Gospels,
                    books = listOf(book(BookId.MAT), book(BookId.JHN)),
                ),
                EpisodeBookGroupUiModel(
                    group = BookGroup.Revelation,
                    books = listOf(book(BookId.REV)),
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN no books WHEN grouping THEN lists no group`() {
        // Given
        val books = emptyList<EpisodeBookUiModel>()

        // When
        val groups = mapper.toGroups(books)

        // Then
        assertEquals(emptyList(), groups)
    }

    private fun createGenesisCatalog(
        episodeNumber: Int,
        progress: List<EpisodeProgressModel>,
    ): EpisodeCatalogModel.Loaded = createCatalog(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(episodeNumber)),
                progress = progress,
            ),
        ),
        comingSoonBookIds = emptyList(),
    )

    private fun createCatalog(
        series: List<EpisodeSeriesProgressModel>,
        comingSoonBookIds: List<BookId>,
    ): EpisodeCatalogModel.Loaded = EpisodeCatalogModel.Loaded(
        series = series,
        comingSoonBookIds = comingSoonBookIds,
        hasFailedSeries = false,
    )

    private fun book(bookId: BookId): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookId.name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 1,
        percent = 0,
        isCompleted = false,
        isComingSoon = false,
        unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
    )

    private companion object {
        const val COVER_URL = "https://media.example.test/EXO/cover.webp"
    }
}
