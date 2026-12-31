package com.quare.bibleplanner.core.chapterlistening.domain.repository

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioResultModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

interface ChapterAudioRepository {
    // Why: playing a chapter may spend the free one of the day; downloading it ahead only reports an unlock already made.
    suspend fun loadChapterAudio(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
        isForPlayback: Boolean,
    ): ChapterAudioResultModel

    suspend fun refresh(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
    )

    suspend fun evict(audioPath: String)

    // Why: only whoever plays the audio knows it has something to play, which is what spends the free listening.
    suspend fun markPlayed(chapter: ChapterLocationModel)

    suspend fun giveBackFreeListening(chapter: ChapterLocationModel)
}
