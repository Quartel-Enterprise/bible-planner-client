package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.mapper.toListeningAnalyticsParams
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RecordChapterListeningUnlock
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.UnlockFreeChapterListening
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

internal class UnlockFreeChapterListeningUseCase(
    private val recordChapterListeningUnlock: RecordChapterListeningUnlock,
    private val trackEvent: TrackEvent,
) : UnlockFreeChapterListening {
    override suspend fun invoke(chapter: ChapterLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_FREE_UNLOCKED,
            params = chapter.toListeningAnalyticsParams(),
        )
        recordChapterListeningUnlock(
            chapter = chapter,
            source = ListeningUnlockSource.FREE,
        )
    }
}
