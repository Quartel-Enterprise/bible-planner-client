package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveEpisodeDownloadedBooksUseCaseTest {
    @Test
    fun `GIVEN two episodes of one book and one of another kept WHEN observing THEN gives each book once`() = runTest {
        // Given
        val repository = FakeEpisodeDownloadRepository(
            isSupported = true,
            calls = mutableListOf(),
        )
        repository.downloads.value = listOf(
            download(BookId.GEN, 1),
            download(BookId.GEN, 2),
            download(BookId.EXO, 1),
        )

        // When
        val model = ObserveEpisodeDownloadedBooksUseCase(repository)().first()

        // Then
        assertEquals(
            EpisodeDownloadedBooksModel(
                isSupported = true,
                bookIds = setOf(BookId.GEN, BookId.EXO),
            ),
            model,
        )
    }

    @Test
    fun `GIVEN a platform without downloads WHEN observing THEN tells they are not supported`() = runTest {
        // Given
        val repository = FakeEpisodeDownloadRepository(
            isSupported = false,
            calls = mutableListOf(),
        )

        // When
        val model = ObserveEpisodeDownloadedBooksUseCase(repository)().first()

        // Then
        assertEquals(
            EpisodeDownloadedBooksModel(
                isSupported = false,
                bookIds = emptySet(),
            ),
            model,
        )
    }

    private fun download(
        bookId: BookId,
        episode: Int,
    ): EpisodeDownloadModel = EpisodeDownloadModel(
        key = EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episode,
            language = Language.ENGLISH,
        ),
        version = 1,
        sizeBytes = 1_000L,
        downloadedAtEpochMillis = 1_000L,
    )
}
