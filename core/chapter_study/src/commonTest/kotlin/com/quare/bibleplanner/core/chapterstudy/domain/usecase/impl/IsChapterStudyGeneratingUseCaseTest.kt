package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyGenerationJob
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyGenerationStatus
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.testing.createChapterStudy
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsChapterStudyGeneratingUseCaseTest {
    private lateinit var useCase: IsChapterStudyGeneratingUseCase

    @Test
    fun `GIVEN a chapter study being generated beside a done one WHEN asking THEN one is generating`() {
        // Given
        prepareScenario(
            statuses = listOf(
                ChapterStudyGenerationStatus.Done(createChapterStudy()),
                ChapterStudyGenerationStatus.Generating,
            ),
        )

        // When
        val isGenerating = useCase()

        // Then
        assertTrue(isGenerating)
    }

    @Test
    fun `GIVEN only done and failed chapter studies WHEN asking THEN none is generating`() {
        // Given
        prepareScenario(
            statuses = listOf(
                ChapterStudyGenerationStatus.Done(createChapterStudy()),
                ChapterStudyGenerationStatus.Failed(
                    isLimitReached = false,
                    isOffline = true,
                ),
            ),
        )

        // When
        val isGenerating = useCase()

        // Then
        assertFalse(isGenerating)
    }

    @Test
    fun `GIVEN no chapter study WHEN asking THEN none is generating`() {
        // Given
        prepareScenario(statuses = emptyList())

        // When
        val isGenerating = useCase()

        // Then
        assertFalse(isGenerating)
    }

    private fun createJob(
        chapterNumber: Int,
        status: ChapterStudyGenerationStatus,
    ): ChapterStudyGenerationJob = ChapterStudyGenerationJob(
        target = ChapterStudyTargetModel(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber,
        ),
        phase = null,
        status = status,
    )

    private fun prepareScenario(statuses: List<ChapterStudyGenerationStatus>) {
        val coordinator = FakeChapterStudyGenerationCoordinator()
        coordinator.jobsFlow.value = statuses.mapIndexed(::createJob)
        useCase = IsChapterStudyGeneratingUseCase(coordinator)
    }
}
