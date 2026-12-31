package com.quare.bibleplanner.core.daystudy.domain.usecase

import com.quare.bibleplanner.core.backgroundwork.domain.IsDayStudyGenerating
import com.quare.bibleplanner.core.daystudy.domain.coordinator.DayStudyGenerationCoordinator

internal class IsDayStudyGeneratingUseCase(
    private val coordinator: DayStudyGenerationCoordinator,
) : IsDayStudyGenerating {
    override fun invoke(): Boolean = coordinator.getGeneratingCount(excludingKey = null) > 0
}
