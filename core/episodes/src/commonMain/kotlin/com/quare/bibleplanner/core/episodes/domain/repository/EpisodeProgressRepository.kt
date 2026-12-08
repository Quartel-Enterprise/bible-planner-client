package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow

interface EpisodeProgressRepository {
    fun observeBookProgress(bookId: BookId): Flow<List<EpisodeProgressModel>>

    // Why: callers throttle while playing (on pause, seek, finish and every few seconds); each save is a synced write.
    suspend fun saveProgress(
        bookId: BookId,
        episode: Int,
        language: Language,
        positionSeconds: Double,
        isFinished: Boolean,
    )
}
