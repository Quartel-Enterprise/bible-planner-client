package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.backgroundwork.domain.IsChapterStudyGenerating
import com.quare.bibleplanner.core.backgroundwork.domain.IsDayStudyGenerating
import com.quare.bibleplanner.core.backgroundwork.domain.IsListeningInProgress
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsBackgroundWorkInProgress

/*
 * Why: what a person leaves the app running and an install would end for good. A study being generated is lost with the
 * process, and so is the ad they watched for it. The downloads aren't here: they go on by themselves once it is back.
 */
internal class IsBackgroundWorkInProgressUseCase(
    private val isListeningInProgress: IsListeningInProgress,
    private val isDayStudyGenerating: IsDayStudyGenerating,
    private val isChapterStudyGenerating: IsChapterStudyGenerating,
) : IsBackgroundWorkInProgress {
    override fun invoke(): Boolean = isListeningInProgress() || isDayStudyGenerating() || isChapterStudyGenerating()
}
