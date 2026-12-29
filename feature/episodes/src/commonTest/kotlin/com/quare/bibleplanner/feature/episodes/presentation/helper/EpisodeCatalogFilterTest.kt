package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeCatalogFilterTest {
    private val filter = EpisodeCatalogFilter(BookGroupMapper())
    private val noDownloads = EpisodeDownloadedBooksModel(
        isSupported = true,
        bookIds = emptySet(),
    )

    // Genesis heard partway, Exodus untouched, Matthew heard to the end, John still coming.
    private val genesisSeries = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
        progress = listOf(
            progress(
                episode = 0,
                positionSeconds = 30.0,
            ),
        ),
    )
    private val exodusSeries = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(episode(0)),
    )
    private val matthewSeries = seriesProgress(
        bookId = BookId.MAT,
        episodes = listOf(episode(0)),
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
            ),
        ),
    )
    private val series = listOf(genesisSeries, exodusSeries, matthewSeries)
    private val genesis = publishedBook(bookId = BookId.GEN)
    private val exodus = publishedBook(bookId = BookId.EXO)
    private val matthew = publishedBook(
        bookId = BookId.MAT,
        isCompleted = true,
    )
    private val john = comingSoonBook(BookId.JHN)
    private val books = listOf(genesis, exodus, matthew, john)

    @Test
    fun `GIVEN no filter on WHEN filtering THEN keeps every book in its order`() {
        // Given
        val activeFilters = emptySet<EpisodeFilterType>()

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(books, result)
    }

    @Test
    fun `GIVEN the Old Testament filter WHEN filtering THEN keeps only the Old Testament books`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.OldTestament)

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(listOf(genesis, exodus), result)
    }

    @Test
    fun `GIVEN the New Testament filter WHEN filtering THEN keeps the New Testament books with those coming soon`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.NewTestament)

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(listOf(matthew, john), result)
    }

    @Test
    fun `GIVEN the not started filter WHEN filtering THEN keeps the untouched series without those coming soon`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.NotStarted)

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(listOf(exodus), result)
    }

    @Test
    fun `GIVEN the in progress filter WHEN filtering THEN keeps the series heard partway`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.InProgress)

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(listOf(genesis), result)
    }

    @Test
    fun `GIVEN the completed filter WHEN filtering THEN keeps the series heard to the end`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.Completed)

        // When
        val result = filter(activeFilters)

        // Then
        assertEquals(listOf(matthew), result)
    }

    @Test
    fun `GIVEN a series with one of two episodes finished WHEN filtering in progress THEN keeps it`() {
        // Given
        val halfHeard = seriesProgress(
            bookId = BookId.EXO,
            episodes = listOf(episode(0), episode(1)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            ),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.InProgress),
            series = listOf(halfHeard),
            books = listOf(exodus),
        )

        // Then
        assertEquals(listOf(exodus), result)
    }

    @Test
    fun `GIVEN progress only on an unpublished episode WHEN filtering not started THEN keeps it`() {
        // Given
        val unpublishedProgress = seriesProgress(
            bookId = BookId.EXO,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 7,
                    positionSeconds = 120.0,
                    isFinished = true,
                ),
            ),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.NotStarted),
            series = listOf(unpublishedProgress),
            books = listOf(exodus),
        )

        // Then
        assertEquals(listOf(exodus), result)
    }

    @Test
    fun `GIVEN progress only on an unpublished episode WHEN filtering in progress THEN leaves the series out`() {
        // Given
        val unpublishedProgress = seriesProgress(
            bookId = BookId.EXO,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 7,
                    positionSeconds = 120.0,
                ),
            ),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.InProgress),
            series = listOf(unpublishedProgress),
            books = listOf(exodus),
        )

        // Then
        assertEquals(emptyList(), result)
    }

    @Test
    fun `GIVEN progress saved at the very start WHEN filtering not started THEN keeps it`() {
        // Given
        val openedOnly = seriesProgress(
            bookId = BookId.EXO,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 0,
                    positionSeconds = 0.0,
                ),
            ),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.NotStarted),
            series = listOf(openedOnly),
            books = listOf(exodus),
        )

        // Then
        assertEquals(listOf(exodus), result)
    }

    @Test
    fun `GIVEN the downloaded filter WHEN filtering THEN keeps only the books with an episode kept`() {
        // Given
        val downloaded = EpisodeDownloadedBooksModel(
            isSupported = true,
            bookIds = setOf(BookId.EXO),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.Downloaded),
            downloaded = downloaded,
        )

        // Then
        assertEquals(listOf(exodus), result)
    }

    @Test
    fun `GIVEN a download left for a book now coming soon WHEN filtering downloaded THEN leaves the book out`() {
        // Given
        val downloaded = EpisodeDownloadedBooksModel(
            isSupported = true,
            bookIds = setOf(BookId.JHN),
        )

        // When
        val result = filter(
            activeFilters = setOf(EpisodeFilterType.Downloaded),
            downloaded = downloaded,
        )

        // Then
        assertEquals(emptyList(), result)
    }

    @Test
    fun `GIVEN a testament and a progress filter WHEN filtering THEN keeps only the books matching both`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.NewTestament, EpisodeFilterType.NotStarted)
        val books = listOf(genesis, exodus, matthew, john, publishedBook(bookId = BookId.REV))

        // When
        val result = filter(
            activeFilters = activeFilters,
            books = books,
        )

        // Then
        assertEquals(listOf(publishedBook(bookId = BookId.REV)), result)
    }

    @Test
    fun `GIVEN the downloaded and a testament filter WHEN filtering THEN keeps only the downloaded books of it`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.OldTestament, EpisodeFilterType.Downloaded)
        val downloaded = EpisodeDownloadedBooksModel(
            isSupported = true,
            bookIds = setOf(BookId.GEN, BookId.MAT),
        )

        // When
        val result = filter(
            activeFilters = activeFilters,
            downloaded = downloaded,
        )

        // Then
        assertEquals(listOf(genesis), result)
    }

    @Test
    fun `GIVEN downloads supported WHEN listing the options THEN offers every filter with the ones on selected`() {
        // Given
        val activeFilters = setOf(EpisodeFilterType.NewTestament, EpisodeFilterType.Downloaded)

        // When
        val options = filter.toOptions(
            options = EpisodeFilterType.entries.map { type ->
                FilterOptionModel(
                    type = type,
                    isSelected = type in activeFilters,
                )
            },
            downloaded = noDownloads,
        )

        // Then
        assertEquals(
            listOf(
                FilterOptionModel(
                    type = EpisodeFilterType.OldTestament,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = EpisodeFilterType.NewTestament,
                    isSelected = true,
                ),
                FilterOptionModel(
                    type = EpisodeFilterType.NotStarted,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = EpisodeFilterType.InProgress,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = EpisodeFilterType.Completed,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = EpisodeFilterType.Downloaded,
                    isSelected = true,
                ),
            ),
            options,
        )
    }

    @Test
    fun `GIVEN downloads not supported WHEN listing the options THEN leaves the downloaded filter out`() {
        // Given
        val downloaded = EpisodeDownloadedBooksModel(
            isSupported = false,
            bookIds = emptySet(),
        )

        // When
        val options = filter.toOptions(
            options = EpisodeFilterType.entries.map { type ->
                FilterOptionModel(
                    type = type,
                    isSelected = false,
                )
            },
            downloaded = downloaded,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeFilterType.OldTestament,
                EpisodeFilterType.NewTestament,
                EpisodeFilterType.NotStarted,
                EpisodeFilterType.InProgress,
                EpisodeFilterType.Completed,
            ),
            options.map { option -> option.type },
        )
    }

    private fun filter(
        activeFilters: Set<EpisodeFilterType>,
        series: List<EpisodeSeriesProgressModel> = this.series,
        books: List<EpisodeBookUiModel> = this.books,
        downloaded: EpisodeDownloadedBooksModel = noDownloads,
    ): List<EpisodeBookUiModel> = books.filter(
        filter.createPredicate(
            series = series,
            activeFilters = activeFilters,
            downloaded = downloaded,
        ),
    )

    private fun publishedBook(
        bookId: BookId,
        isCompleted: Boolean = false,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookId.name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 1,
        percent = 0,
        isCompleted = isCompleted,
        isComingSoon = false,
        unstartedAccess = null,
    )

    private fun comingSoonBook(bookId: BookId): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookId.name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
        unstartedAccess = null,
    )
}
