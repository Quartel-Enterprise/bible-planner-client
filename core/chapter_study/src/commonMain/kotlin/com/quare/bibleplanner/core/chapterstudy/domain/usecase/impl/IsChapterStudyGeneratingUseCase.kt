package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.backgroundwork.domain.IsChapterStudyGenerating
import com.quare.bibleplanner.core.chapterstudy.domain.coordinator.ChapterStudyGenerationCoordinator

internal class IsChapterStudyGeneratingUseCase(
    private val coordinator: ChapterStudyGenerationCoordinator,
) : IsChapterStudyGenerating {
    override fun invoke(): Boolean = coordinator.getGeneratingCount(excluding = null) > 0
}
