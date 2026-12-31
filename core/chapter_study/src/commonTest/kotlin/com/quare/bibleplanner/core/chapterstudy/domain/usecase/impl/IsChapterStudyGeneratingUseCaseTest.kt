package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsChapterStudyGeneratingUseCaseTest {
    private lateinit var coordinator: FakeChapterStudyGenerationCoordinator
    private lateinit var useCase: IsChapterStudyGeneratingUseCase

    @Test
    fun `GIVEN a chapter study being generated WHEN asking THEN one is generating`() {
        // Given
        prepareScenario(generatingCount = 1)

        // When
        val isGenerating = useCase()

        // Then
        assertTrue(isGenerating)
    }

    @Test
    fun `GIVEN no chapter study being generated WHEN asking THEN none is generating`() {
        // Given
        prepareScenario(generatingCount = 0)

        // When
        val isGenerating = useCase()

        // Then
        assertFalse(isGenerating)
    }

    @Test
    fun `GIVEN any chapter WHEN asking THEN no chapter is left out of the count`() {
        // Given
        prepareScenario(generatingCount = 1)

        // When
        useCase()

        // Then
        assertTrue(coordinator.generatingCountExclusions.isEmpty())
    }

    private fun prepareScenario(generatingCount: Int) {
        // The fake keeps the count apart from the jobs, while the real coordinator derives it from them.
        coordinator = FakeChapterStudyGenerationCoordinator()
        coordinator.generatingCount = generatingCount
        useCase = IsChapterStudyGeneratingUseCase(coordinator)
    }
}
