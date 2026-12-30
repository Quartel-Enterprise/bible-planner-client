package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsListeningInProgress
import com.quare.bibleplanner.core.chapterstudy.domain.coordinator.ChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.coordinator.DayStudyGenerationCoordinator
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsBackgroundWorkInProgress

/*
 * Why: what a person leaves the app running and an install would end for good. A study being generated is lost with the
 * process, and so is the ad they watched for it. The downloads aren't here: they go on by themselves once it is back.
 */
internal class IsBackgroundWorkInProgressUseCase(
    private val isListeningInProgress: IsListeningInProgress,
    private val dayStudyGenerationCoordinator: DayStudyGenerationCoordinator,
    private val chapterStudyGenerationCoordinator: ChapterStudyGenerationCoordinator,
) : IsBackgroundWorkInProgress {
    override fun invoke(): Boolean = isListeningInProgress() ||
        dayStudyGenerationCoordinator.getGeneratingCount(excludingKey = null) > 0 ||
        chapterStudyGenerationCoordinator.jobs.value.any { job ->
            job.status == ChapterStudyGenerationStatus.Generating
        }
}
