package com.quare.bibleplanner.feature.day.domain.usecase

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayPassageReadStatusUseCase
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy

internal class ToggleChapterReadStatusUseCase(
    private val calculateChapterReadStatus: IsChapterReadStatusUseCase,
    private val updateDayPassageReadStatus: UpdateDayPassageReadStatusUseCase,
) {
    suspend operator fun invoke(
        weekNumber: Int,
        dayNumber: Int,
        strategy: UpdateReadStatusOfPassageStrategy,
        passage: PassageModel,
        readingPlanType: ReadingPlanType,
    ): Result<Boolean> = calculateChapterReadStatus(
        passage = passage,
        strategy = strategy,
    ).fold(
        onSuccess = { newReadStatus ->
            updateDayPassageReadStatus(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
                passageIndex = strategy.passageIndex,
                chapterIndex = strategy.chapterIndexOrNull(),
                isRead = newReadStatus,
                readingPlanType = readingPlanType,
            ).map { newReadStatus }
        },
        onFailure = { error -> Result.failure(error) },
    )

    private fun UpdateReadStatusOfPassageStrategy.chapterIndexOrNull(): Int? = when (this) {
        is UpdateReadStatusOfPassageStrategy.Chapter -> chapterIndex
        is UpdateReadStatusOfPassageStrategy.EntireBook -> null
    }
}
