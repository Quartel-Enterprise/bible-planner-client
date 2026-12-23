package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveChapterListeningAvailability {
    operator fun invoke(): Flow<ChapterListeningAvailabilityModel>
}
