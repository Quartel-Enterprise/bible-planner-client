package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MarkEpisodeNotListenedUseCaseTest {
    private lateinit var useCase: MarkEpisodeNotListenedUseCase
    private lateinit var repository: FakeEpisodeProgressRepository

    @BeforeTest
    fun setUp() {
        repository = FakeEpisodeProgressRepository()
        useCase = MarkEpisodeNotListenedUseCase(repository)
    }

    @Test
    fun `GIVEN an episode WHEN marking it not listened THEN marks it not listened in the repository`() = runTest {
        // When
        useCase(
            bookId = BookId.EXO,
            episode = 4,
        )

        // Then
        assertEquals(listOf(BookId.EXO to 4), repository.notListenedMarks)
    }
}
