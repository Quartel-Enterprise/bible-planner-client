package com.quare.bibleplanner.core.chapterlistening.domain.controller

import com.quare.bibleplanner.core.chapterlistening.domain.mapper.toWholeChapterSegment
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterDirectionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

interface ChapterListeningController {
    val isSupported: Boolean
    val state: StateFlow<ChapterListeningStateModel>
    val events: Flow<ChapterListeningEventModel>

    fun startChapter(
        chapter: ChapterLocationModel,
        shouldForceCanonOrder: Boolean,
    ) {
        startSegment(
            segment = chapter.toWholeChapterSegment(),
            shouldForceCanonOrder = shouldForceCanonOrder,
        )
    }

    fun startSegment(
        segment: ListeningSegmentModel,
        shouldForceCanonOrder: Boolean,
    )

    fun startDayReading(
        day: ListeningDayModel,
        chapter: ChapterLocationModel,
    )

    fun followReader(chapter: ChapterLocationModel)

    fun continueLockedChapter()

    fun togglePlayPause()

    fun nextVerse()

    fun previousVerse()

    fun skipToVerse(verseIndex: Int)

    // Why: in the time the player shows, which the speed shortens; back when negative.
    fun skipBy(offset: Duration)

    fun nextChapter()

    fun previousChapter()

    fun moveToAdjacentChapter(
        direction: ChapterDirectionModel,
        chapter: ChapterLocationModel,
        shouldPlay: Boolean,
    )

    suspend fun getAdjacentChapter(direction: ChapterDirectionModel): ChapterLocationModel?

    fun stop()

    fun setSpeed(speed: Float)

    fun setSleepTimer(option: ListeningSleepTimerOption)

    fun setAutoNextEnabled(isEnabled: Boolean)

    fun setWordHighlightEnabled(isEnabled: Boolean)

    fun dismissFinishOffer()
}
