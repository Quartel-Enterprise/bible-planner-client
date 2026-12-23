package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SeedWatchContentUseCaseTest {
    private val currentTimestamp = 1_766_448_000_000L

    @Test
    fun `GIVEN a new install WHEN seeding THEN returns with the books and the start date in place`() = runTest {
        // Given
        val booksRepository = FakeBooksRepository(books = emptyList())
        val planRepository = FakePlanRepository(
            plans = emptyMap(),
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val seedWatchContent = SeedWatchContentUseCase(
            initializeBooksIfNeeded = InitializeBooksIfNeededUseCase(booksRepository),
            ensureDefaultPlanStartDate = EnsureDefaultPlanStartDateUseCase(
                planRepository = planRepository,
                currentTimestampProvider = { currentTimestamp },
            ),
        )

        // When
        seedWatchContent()

        // Then
        assertEquals(1, booksRepository.initializationCount)
        assertEquals(listOf(currentTimestamp), planRepository.seededTimestamps)
    }
}
