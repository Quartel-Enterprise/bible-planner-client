package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MarkSeriesCelebratedUseCaseTest {
    private lateinit var useCase: MarkSeriesCelebratedUseCase
    private lateinit var repository: FakeEpisodeSeriesAchievementRepository

    @BeforeTest
    fun setUp() {
        repository = FakeEpisodeSeriesAchievementRepository(initialCounts = emptyMap())
        useCase = MarkSeriesCelebratedUseCase(repository)
    }

    @Test
    fun `GIVEN a finished series WHEN marking it celebrated THEN stores its episode count`() = runTest {
        // When
        useCase(
            bookId = BookId.GEN,
            episodeCount = 16,
        )

        // Then
        assertEquals(listOf(BookId.GEN to 16), repository.marks)
    }
}
