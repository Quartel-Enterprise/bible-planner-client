package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow

internal class FakeEpisodeProgressRepository : EpisodeProgressRepository {
    val listenedMarks = mutableListOf<Triple<BookId, Int, Language>>()
    val notListenedMarks = mutableListOf<Pair<BookId, Int>>()

    override fun observeBookProgress(bookId: BookId): Flow<List<EpisodeProgressModel>> = error("unused")

    override suspend fun saveProgress(
        bookId: BookId,
        episode: Int,
        language: Language,
        positionSeconds: Double,
        isFinished: Boolean,
    ): Unit = error("unused")

    override suspend fun markListened(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        listenedMarks += Triple(
            first = bookId,
            second = episode,
            third = language,
        )
    }

    override suspend fun markNotListened(
        bookId: BookId,
        episode: Int,
    ) {
        notListenedMarks += bookId to episode
    }
}
