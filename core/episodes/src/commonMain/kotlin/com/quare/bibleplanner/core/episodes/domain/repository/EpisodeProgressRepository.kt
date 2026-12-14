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

    // Why: keeps the saved position, so replaying the episode still resumes where the reader stopped.
    suspend fun markListened(
        bookId: BookId,
        episode: Int,
        language: Language,
    )

    // Why: clears every language and the position, since a row finished in any language still counts as listened.
    suspend fun markNotListened(
        bookId: BookId,
        episode: Int,
    )
}
