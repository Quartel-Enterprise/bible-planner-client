package com.quare.bibleplanner.core.daystudy.domain.usecase

import com.quare.bibleplanner.core.daystudy.testing.FakeDayStudyGenerationCoordinator
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsDayStudyGeneratingUseCaseTest {
    private lateinit var coordinator: FakeDayStudyGenerationCoordinator
    private lateinit var useCase: IsDayStudyGeneratingUseCase

    @Test
    fun `GIVEN a day study being generated WHEN asking THEN one is generating`() {
        // Given
        prepareScenario(generatingCount = 1)

        // When
        val isGenerating = useCase()

        // Then
        assertTrue(isGenerating)
    }

    @Test
    fun `GIVEN no day study being generated WHEN asking THEN none is generating`() {
        // Given
        prepareScenario(generatingCount = 0)

        // When
        val isGenerating = useCase()

        // Then
        assertFalse(isGenerating)
    }

    @Test
    fun `GIVEN any day WHEN asking THEN no day is left out of the count`() {
        // Given
        prepareScenario(generatingCount = 1)

        // When
        useCase()

        // Then
        assertTrue(coordinator.generatingCountExcludedKeys.isEmpty())
    }

    private fun prepareScenario(generatingCount: Int) {
        // The fake keeps the count apart from the jobs, while the real coordinator derives it from them.
        coordinator = FakeDayStudyGenerationCoordinator(pendingOpenKey = null)
        coordinator.generatingCount = generatingCount
        useCase = IsDayStudyGeneratingUseCase(coordinator)
    }
}
