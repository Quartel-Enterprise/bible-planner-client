package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveChapterListeningAvailability
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveIsChapterListeningEnabledUseCase(
    private val observeChapterListeningAvailability: ObserveChapterListeningAvailability,
) : ObserveIsChapterListeningEnabled {
    override fun invoke(): Flow<Boolean> = observeChapterListeningAvailability()
        .map { availability -> availability == ChapterListeningAvailabilityModel.AVAILABLE }
        .distinctUntilChanged()
}
