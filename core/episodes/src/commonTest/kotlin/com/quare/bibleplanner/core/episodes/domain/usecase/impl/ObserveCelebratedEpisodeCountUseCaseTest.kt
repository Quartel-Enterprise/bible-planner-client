package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ObserveCelebratedEpisodeCountUseCaseTest {
    private lateinit var useCase: ObserveCelebratedEpisodeCountUseCase

    @BeforeTest
    fun setUp() {
        useCase = ObserveCelebratedEpisodeCountUseCase(
            FakeEpisodeSeriesAchievementRepository(initialCounts = mapOf(BookId.GEN to 16)),
        )
    }

    @Test
    fun `GIVEN a celebrated series WHEN observing its count THEN returns the count celebrated`() = runTest {
        // When
        val count = useCase(BookId.GEN).first()

        // Then
        assertEquals(16, count)
    }

    @Test
    fun `GIVEN a series never celebrated WHEN observing its count THEN returns null`() = runTest {
        // When
        val count = useCase(BookId.EXO).first()

        // Then
        assertNull(count)
    }
}
